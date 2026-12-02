package uz.kapitalbank.allocation.engine;

import io.jmix.core.FetchPlan;
import io.jmix.core.Messages;
import io.jmix.core.SaveContext;
import io.jmix.core.UnconstrainedDataManager;
import org.jspecify.annotations.Nullable;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import uz.kapitalbank.allocation.entity.AllocModel;
import uz.kapitalbank.allocation.entity.AllocStep;
import uz.kapitalbank.allocation.entity.AmountSource;
import uz.kapitalbank.allocation.entity.CalcRun;
import uz.kapitalbank.allocation.entity.CalcRunStep;
import uz.kapitalbank.allocation.entity.LinkSource;
import uz.kapitalbank.allocation.entity.Metric;
import uz.kapitalbank.allocation.entity.MetricGrain;
import uz.kapitalbank.allocation.entity.StepStatus;
import uz.kapitalbank.allocation.metric.MetricCalculator;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Calculates an allocation model for a period: every step distributes donor amounts to receivers
 * along the links active in the period, in proportion to the link weights.
 * <p>
 * The result of the model for the period is replaced as a whole; when a step fails its control
 * or an error occurs, the previous result stays.
 */
@Service
public class AllocationEngine {

    private static final String WEIGHT_TOLERANCE = "0.000000001";
    private static final String ACTIVE_LINK = "l.start_date <= :pe AND (l.end_date IS NULL OR l.end_date >= :ps)"
            + " AND l.weight_mode <> 'NONE'";
    private static final String DONOR_IN_LINK_GROUP = "EXISTS (SELECT 1 FROM tmp_obj o JOIN tmp_closure c"
            + " ON c.group_id = o.group_id WHERE o.object_id = d.object_id AND c.root_id = l.from_group_id)";

    private final NamedParameterJdbcTemplate jdbc;
    private final TransactionTemplate transaction;
    private final UnconstrainedDataManager dataManager;
    private final MetricCalculator metricCalculator;
    private final Messages messages;

    public AllocationEngine(DataSource dataSource, UnconstrainedDataManager dataManager,
                            MetricCalculator metricCalculator, Messages messages) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
        this.transaction = new TransactionTemplate(new DataSourceTransactionManager(dataSource));
        this.dataManager = dataManager;
        this.metricCalculator = metricCalculator;
        this.messages = messages;
    }

    /**
     * Recalculates the metrics the model needs, calculates its steps and records their control figures.
     *
     * @param run run with the model and the period
     * @throws ModelConfigException when the model settings do not allow a calculation
     */
    public ModelRunResult run(CalcRun run) {
        AllocModel model = loadModel(run.getModel().getId());
        List<AllocStep> steps = model.getSteps().stream().sorted(Comparator.comparing(AllocStep::getStepNo)).toList();
        validate(steps);
        LocalDate periodStart = run.getPeriodStart();
        LocalDate periodEnd = run.getPeriodEnd();
        Set<UUID> calculatedMetrics = new LinkedHashSet<>();
        for (AllocStep step : steps) {
            if (step.getAmountMetric() != null) {
                calculateMetric(step.getAmountMetric().getId(), run, calculatedMetrics);
            }
            weightMetrics(step, periodStart, periodEnd).forEach(id -> calculateMetric(id, run, calculatedMetrics));
        }

        List<ModelRunResult.StepOutcome> outcomes = new ArrayList<>();
        MapSqlParameterSource base = new MapSqlParameterSource()
                .addValue("model", model.getId())
                .addValue("run", run.getId())
                .addValue("ps", periodStart)
                .addValue("pe", periodEnd);
        jdbc.queryForList("SELECT alloc.ensure_result_partition(:ps)", base);
        AtomicReference<AllocStep> stepInProgress = new AtomicReference<>();
        Long resultRows;
        try {
            resultRows = transaction.execute(status -> {
                prepare(base);
                List<Integer> forwardingSteps = new ArrayList<>();
                for (AllocStep step : steps) {
                    stepInProgress.set(step);
                    ModelRunResult.StepOutcome outcome = runStep(step, forwardingSteps, base);
                    outcomes.add(outcome);
                    if (outcome.status() == StepStatus.CONTROL_FAILED) {
                        status.setRollbackOnly();
                        return 0L;
                    }
                    if (step.getAmountSource() == AmountSource.PREV_STEPS) {
                        forwardingSteps.add(step.getStepNo());
                    }
                }
                return jdbc.queryForObject("SELECT count(*) FROM alloc.alloc_result WHERE run_id = :run", base, Long.class);
            });
        } catch (RuntimeException e) {
            outcomes.add(failedOutcome(stepInProgress.get(), e));
            try {
                saveStepOutcomes(run, discarded(outcomes));
            } catch (RuntimeException saveError) {
                e.addSuppressed(saveError);
            }
            throw e;
        }
        boolean controlFailed = outcomes.stream().anyMatch(o -> o.status() == StepStatus.CONTROL_FAILED);
        List<ModelRunResult.StepOutcome> recorded = controlFailed ? discarded(outcomes) : outcomes;
        saveStepOutcomes(run, recorded);
        return new ModelRunResult(controlFailed, resultRows == null ? 0 : resultRows, recorded);
    }

    private ModelRunResult.StepOutcome failedOutcome(@Nullable AllocStep step, RuntimeException error) {
        return new ModelRunResult.StepOutcome(step == null ? 0 : step.getStepNo(), step == null ? "" : step.getStepName(),
                StepStatus.FAILED, 0, 0, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, 0, error.getMessage());
    }

    private List<ModelRunResult.StepOutcome> discarded(List<ModelRunResult.StepOutcome> outcomes) {
        String note = messages.getMessage(AllocationEngine.class, "stepResultDiscarded");
        return outcomes.stream()
                .map(outcome -> outcome.message() == null ? outcome.withMessage(note) : outcome)
                .toList();
    }

    private void prepare(MapSqlParameterSource base) {
        jdbc.update("""
                CREATE TEMP TABLE tmp_closure ON COMMIT DROP AS
                WITH RECURSIVE c(root_id, group_id) AS (
                    SELECT id, id FROM alloc.object_group
                    UNION ALL
                    SELECT c.root_id, g.id FROM alloc.object_group g JOIN c ON g.parent_id = c.group_id)
                SELECT root_id, group_id FROM c""", base);
        jdbc.update("CREATE INDEX ON tmp_closure (root_id, group_id)", base);
        jdbc.update("""
                CREATE TEMP TABLE tmp_obj ON COMMIT DROP AS
                SELECT id AS object_id, group_id, object_code FROM alloc.alloc_object
                WHERE start_date <= :pe AND (end_date IS NULL OR end_date >= :ps)""", base);
        jdbc.update("CREATE UNIQUE INDEX ON tmp_obj (object_id)", base);
        jdbc.update("CREATE INDEX ON tmp_obj (group_id)", base);
        jdbc.update("""
                CREATE TEMP TABLE tmp_donor (donor_key text PRIMARY KEY, object_id uuid, subject_code text,
                    amount numeric(28, 2) NOT NULL) ON COMMIT DROP""", base);
        jdbc.update("""
                CREATE TEMP TABLE tmp_pair (link_id uuid NOT NULL, donor_key text NOT NULL, receiver_id uuid NOT NULL,
                    weight_mode text NOT NULL, weight_pct numeric, metric_id uuid, has_weight boolean NOT NULL,
                    raw numeric, weight numeric) ON COMMIT DROP""", base);
        jdbc.update("""
                CREATE TEMP TABLE tmp_result (donor_key text NOT NULL, object_id uuid, subject_code text,
                    receiver_id uuid NOT NULL, link_id uuid NOT NULL, weight numeric NOT NULL,
                    amount numeric(28, 2) NOT NULL) ON COMMIT DROP""", base);
        jdbc.update("DELETE FROM alloc.alloc_result WHERE model_id = :model AND period_start = :ps", base);
        jdbc.update("DELETE FROM alloc.alloc_unallocated WHERE model_id = :model AND period_start = :ps", base);
    }

    private ModelRunResult.StepOutcome runStep(AllocStep step, List<Integer> forwardingSteps, MapSqlParameterSource base) {
        long startedAt = System.currentTimeMillis();
        boolean subjectStep = step.getLinkSource() == LinkSource.SUBJECT_LINK;
        MapSqlParameterSource params = new MapSqlParameterSource(base.getValues())
                .addValue("stepNo", step.getStepNo())
                .addValue("toGroup", step.getToGroup().getId())
                .addValue("fromGroup", step.getFromGroup() == null ? null : step.getFromGroup().getId())
                .addValue("metric", step.getAmountMetric() == null ? null : step.getAmountMetric().getId())
                .addValue("fromType", subjectStep ? "SUBJECT" : "OBJECT");
        jdbc.update("TRUNCATE tmp_donor", params);
        jdbc.update("TRUNCATE tmp_pair", params);
        jdbc.update("TRUNCATE tmp_result", params);
        fillDonors(step, subjectStep, forwardingSteps, params);
        fillPairs(subjectStep, params);
        fillWeights(params);

        List<String> overloaded = jdbc.queryForList("""
                SELECT donor_key FROM tmp_pair WHERE weight IS NOT NULL
                GROUP BY donor_key HAVING sum(weight) > 1 + %s ORDER BY donor_key LIMIT 5"""
                .formatted(WEIGHT_TOLERANCE), params, String.class);
        BigDecimal source = sum("SELECT COALESCE(sum(amount), 0) FROM tmp_donor", params);
        long donors = count("SELECT count(*) FROM tmp_donor", params);
        if (!overloaded.isEmpty()) {
            return new ModelRunResult.StepOutcome(step.getStepNo(), step.getStepName(), StepStatus.CONTROL_FAILED,
                    donors, 0, source, BigDecimal.ZERO, source, System.currentTimeMillis() - startedAt,
                    messages.formatMessage(AllocationEngine.class, "weightsOver100", overloadedDonors(overloaded, subjectStep)));
        }
        distribute(params);
        insertResult(subjectStep, params);
        insertUnallocated(subjectStep, params);

        BigDecimal allocated = sum("SELECT COALESCE(sum(amount), 0) FROM tmp_result", params);
        long receivers = count("SELECT count(DISTINCT receiver_id) FROM tmp_result", params);
        BigDecimal unallocated = source.subtract(allocated);
        return new ModelRunResult.StepOutcome(step.getStepNo(), step.getStepName(),
                unallocated.signum() == 0 ? StepStatus.SUCCESS : StepStatus.WITH_REST,
                donors, receivers, source, allocated, unallocated, System.currentTimeMillis() - startedAt, null);
    }

    private void fillDonors(AllocStep step, boolean subjectStep, List<Integer> forwardingSteps,
                            MapSqlParameterSource params) {
        String fromGroupFilter = step.getFromGroup() == null ? ""
                : " AND o.group_id IN (SELECT group_id FROM tmp_closure WHERE root_id = :fromGroup)";
        if (subjectStep) {
            jdbc.update("""
                    INSERT INTO tmp_donor (donor_key, object_id, subject_code, amount)
                    SELECT v.subject_code, NULL, v.subject_code, round(sum(v.val), 2)
                    FROM alloc.metric_value v
                    WHERE v.metric_id = :metric AND v.period_start BETWEEN :ps AND :pe
                      AND v.subject_code IS NOT NULL AND v.val IS NOT NULL
                    GROUP BY v.subject_code""", params);
        } else if (step.getAmountSource() == AmountSource.METRIC) {
            jdbc.update("""
                    INSERT INTO tmp_donor (donor_key, object_id, subject_code, amount)
                    SELECT v.object_id::text, v.object_id, NULL, round(sum(v.val), 2)
                    FROM alloc.metric_value v JOIN tmp_obj o ON o.object_id = v.object_id
                    WHERE v.metric_id = :metric AND v.period_start BETWEEN :ps AND :pe
                      AND v.linked_object_id IS NULL AND v.val IS NOT NULL%s
                    GROUP BY v.object_id""".formatted(fromGroupFilter), params);
        } else {
            String forwarded = forwardingSteps.isEmpty() ? "" : """
                     UNION ALL
                    SELECT from_object_id, -amount FROM alloc.alloc_result
                    WHERE run_id = :run AND period_start = :ps AND step_no IN (:forwardingSteps)""";
            jdbc.update("""
                    INSERT INTO tmp_donor (donor_key, object_id, subject_code, amount)
                    SELECT b.object_id::text, b.object_id, NULL, sum(b.amount)
                    FROM (SELECT to_object_id AS object_id, amount FROM alloc.alloc_result
                          WHERE run_id = :run AND period_start = :ps AND step_no < :stepNo%s) b
                    JOIN tmp_obj o ON o.object_id = b.object_id
                    WHERE true%s
                    GROUP BY b.object_id""".formatted(forwarded, fromGroupFilter),
                    new MapSqlParameterSource(params.getValues()).addValue("forwardingSteps", forwardingSteps));
        }
        jdbc.update("DELETE FROM tmp_donor WHERE amount = 0", params);
    }

    private void fillPairs(boolean subjectStep, MapSqlParameterSource params) {
        String linkSource = subjectStep
                ? "alloc.subject_link l JOIN tmp_donor d ON d.subject_code = l.subject_code"
                : "alloc.object_link l JOIN alloc.link_type lt ON lt.id = l.link_type_id"
                + " JOIN tmp_donor d ON (l.from_object_id = d.object_id OR (l.from_group_id IS NOT NULL AND "
                + DONOR_IN_LINK_GROUP + "))";
        jdbc.update("""
                INSERT INTO tmp_pair (link_id, donor_key, receiver_id, weight_mode, weight_pct, metric_id, has_weight)
                SELECT DISTINCT l.id, d.donor_key, rcv.object_id, l.weight_mode, l.weight_pct, l.weight_metric_id, %s
                FROM %s
                JOIN tmp_obj rcv ON (rcv.object_id = l.to_object_id OR (l.to_group_id IS NOT NULL
                     AND rcv.group_id IN (SELECT group_id FROM tmp_closure WHERE root_id = l.to_group_id)))
                WHERE %s
                  AND rcv.group_id IN (SELECT group_id FROM tmp_closure WHERE root_id = :toGroup)
                  AND (d.object_id IS NULL OR rcv.object_id <> d.object_id)"""
                .formatted(subjectStep ? "true" : "lt.has_weight", linkSource, ACTIVE_LINK), params);
    }

    private void fillWeights(MapSqlParameterSource params) {
        jdbc.update("""
                UPDATE tmp_pair p SET weight = CASE
                    WHEN NOT p.has_weight THEN 1
                    WHEN p.weight_mode = 'FIXED_PCT' THEN p.weight_pct / 100.0 / n.cnt
                    ELSE 1.0 / n.cnt END
                FROM (SELECT link_id, donor_key, count(*) AS cnt FROM tmp_pair GROUP BY link_id, donor_key) n
                WHERE n.link_id = p.link_id AND n.donor_key = p.donor_key
                  AND (p.weight_mode <> 'METRIC' OR NOT p.has_weight)""", params);
        jdbc.update("""
                UPDATE tmp_pair p SET raw = mv.val
                FROM (SELECT p2.link_id, p2.donor_key, p2.receiver_id, sum(v.val) AS val
                      FROM tmp_pair p2
                      JOIN alloc.metric m ON m.id = p2.metric_id
                      JOIN alloc.metric_value v ON v.metric_id = p2.metric_id
                           AND v.period_start BETWEEN :ps AND :pe
                           AND ((m.grain = 'OBJECT' AND v.object_id = p2.receiver_id)
                             OR (m.grain = 'LINK' AND v.object_id::text = p2.donor_key
                                 AND v.linked_object_id = p2.receiver_id))
                      WHERE p2.weight_mode = 'METRIC' AND p2.has_weight
                      GROUP BY p2.link_id, p2.donor_key, p2.receiver_id) mv
                WHERE mv.link_id = p.link_id AND mv.donor_key = p.donor_key AND mv.receiver_id = p.receiver_id""", params);
        jdbc.update("""
                UPDATE tmp_pair p SET weight = CASE WHEN p.raw > 0 THEN p.raw / t.total ELSE 0 END
                FROM (SELECT link_id, donor_key, sum(raw) FILTER (WHERE raw > 0) AS total FROM tmp_pair
                      WHERE weight_mode = 'METRIC' AND has_weight GROUP BY link_id, donor_key) t
                WHERE t.link_id = p.link_id AND t.donor_key = p.donor_key
                  AND p.weight_mode = 'METRIC' AND p.has_weight AND t.total > 0 AND p.raw IS NOT NULL""", params);
    }

    private void distribute(MapSqlParameterSource params) {
        jdbc.update("""
                INSERT INTO tmp_result (donor_key, object_id, subject_code, receiver_id, link_id, weight, amount)
                SELECT donor_key, object_id, subject_code, receiver_id, link_id, weight,
                       amount + CASE WHEN rn = 1 THEN expected - allocated ELSE 0 END
                FROM (SELECT p.donor_key, d.object_id, d.subject_code, p.receiver_id, p.link_id,
                             round(p.weight, 10) AS weight,
                             round(d.amount * p.weight, 2) AS amount,
                             sum(round(d.amount * p.weight, 2)) OVER donor AS allocated,
                             CASE WHEN abs(sum(p.weight) OVER donor - 1) < %s THEN d.amount
                                  ELSE round(d.amount * sum(p.weight) OVER donor, 2) END AS expected,
                             row_number() OVER (PARTITION BY p.donor_key
                                                ORDER BY round(p.weight, 10) DESC, rcv.object_code, p.link_id) AS rn
                      FROM tmp_pair p
                      JOIN tmp_donor d ON d.donor_key = p.donor_key
                      JOIN tmp_obj rcv ON rcv.object_id = p.receiver_id
                      WHERE p.weight IS NOT NULL AND p.weight > 0
                      WINDOW donor AS (PARTITION BY p.donor_key)) x""".formatted(WEIGHT_TOLERANCE), params);
    }

    private void insertResult(boolean subjectStep, MapSqlParameterSource params) {
        jdbc.update("""
                INSERT INTO alloc.alloc_result (model_id, period_start, period_end, step_no, from_type,
                    from_object_id, from_subject_code, to_object_id, %s, weight, amount, run_id)
                SELECT :model, :ps, :pe, :stepNo, :fromType, object_id, subject_code, receiver_id, link_id,
                       weight, amount, :run
                FROM tmp_result"""
                .formatted(subjectStep ? "subject_link_id" : "object_link_id"), params);
    }

    private void insertUnallocated(boolean subjectStep, MapSqlParameterSource params) {
        String hasLinks = subjectStep
                ? "EXISTS (SELECT 1 FROM alloc.subject_link l WHERE l.subject_code = d.subject_code AND " + ACTIVE_LINK + ")"
                : "EXISTS (SELECT 1 FROM alloc.object_link l WHERE " + ACTIVE_LINK
                + " AND (l.from_object_id = d.object_id OR (l.from_group_id IS NOT NULL AND " + DONOR_IN_LINK_GROUP + ")))";
        jdbc.update("""
                INSERT INTO alloc.alloc_unallocated (model_id, period_start, period_end, step_no, from_type,
                    from_object_id, from_subject_code, amount_source, amount_allocated, amount_rest, reason, run_id)
                SELECT :model, :ps, :pe, :stepNo, :fromType, d.object_id, d.subject_code, d.amount,
                       COALESCE(a.total, 0), d.amount - COALESCE(a.total, 0),
                       CASE WHEN pc.pairs IS NULL THEN (CASE WHEN %s THEN 'NO_RECEIVERS' ELSE 'NO_LINKS' END)
                            WHEN pc.empty_weights > 0 THEN 'METRIC_EMPTY'
                            ELSE 'WEIGHT_UNDER_100' END,
                       :run
                FROM tmp_donor d
                LEFT JOIN (SELECT donor_key, sum(amount) AS total FROM tmp_result GROUP BY donor_key) a
                       ON a.donor_key = d.donor_key
                LEFT JOIN (SELECT donor_key, count(*) AS pairs, count(*) FILTER (WHERE weight IS NULL) AS empty_weights
                           FROM tmp_pair GROUP BY donor_key) pc ON pc.donor_key = d.donor_key
                WHERE d.amount <> COALESCE(a.total, 0)""".formatted(hasLinks), params);
    }

    private String overloadedDonors(List<String> donorKeys, boolean subjectStep) {
        if (subjectStep) {
            return String.join(", ", donorKeys);
        }
        return String.join(", ", jdbc.queryForList(
                "SELECT object_code FROM tmp_obj WHERE object_id::text IN (:keys) ORDER BY object_code",
                new MapSqlParameterSource("keys", donorKeys), String.class));
    }

    private List<UUID> weightMetrics(AllocStep step, LocalDate periodStart, LocalDate periodEnd) {
        String linkTable = step.getLinkSource() == LinkSource.SUBJECT_LINK ? "alloc.subject_link" : "alloc.object_link";
        return jdbc.queryForList("""
                WITH RECURSIVE c(root_id, group_id) AS (
                    SELECT id, id FROM alloc.object_group
                    UNION ALL
                    SELECT c.root_id, g.id FROM alloc.object_group g JOIN c ON g.parent_id = c.group_id)
                SELECT DISTINCT l.weight_metric_id FROM %s l
                WHERE %s AND l.weight_mode = 'METRIC' AND l.weight_metric_id IS NOT NULL
                  AND (EXISTS (SELECT 1 FROM c WHERE (c.root_id = :toGroup AND c.group_id = l.to_group_id)
                                                  OR (c.root_id = l.to_group_id AND c.group_id = :toGroup))
                    OR EXISTS (SELECT 1 FROM alloc.alloc_object o JOIN c ON c.group_id = o.group_id
                               WHERE o.id = l.to_object_id AND c.root_id = :toGroup))"""
                        .formatted(linkTable, ACTIVE_LINK),
                new MapSqlParameterSource().addValue("ps", periodStart).addValue("pe", periodEnd)
                        .addValue("toGroup", step.getToGroup().getId()), UUID.class);
    }

    private void calculateMetric(UUID metricId, CalcRun run, Set<UUID> calculatedMetrics) {
        if (calculatedMetrics.add(metricId)) {
            Metric metric = dataManager.load(Metric.class).id(metricId).one();
            metricCalculator.calculate(metric, run.getPeriodStart(), run.getPeriodEnd(), run);
        }
    }

    private void validate(List<AllocStep> steps) {
        if (steps.isEmpty()) {
            throw new ModelConfigException(messages.getMessage(AllocationEngine.class, "noSteps"));
        }
        for (AllocStep step : steps) {
            boolean metricAmount = step.getAmountSource() == AmountSource.METRIC;
            boolean subjectStep = step.getLinkSource() == LinkSource.SUBJECT_LINK;
            if (metricAmount && step.getAmountMetric() == null) {
                throw configError("stepMetricRequired", step);
            }
            if (subjectStep && !metricAmount) {
                throw configError("subjectStepNeedsMetric", step);
            }
            if (!metricAmount && step == steps.getFirst()) {
                throw configError("firstStepNeedsMetric", step);
            }
            MetricGrain requiredGrain = subjectStep ? MetricGrain.SUBJECT : MetricGrain.OBJECT;
            if (metricAmount && step.getAmountMetric().getGrain() != requiredGrain) {
                throw configError("stepMetricGrain." + requiredGrain.getId(), step);
            }
        }
    }

    private ModelConfigException configError(String messageKey, AllocStep step) {
        return new ModelConfigException(messages.formatMessage(AllocationEngine.class, messageKey, step.getStepNo()));
    }

    private AllocModel loadModel(UUID modelId) {
        return dataManager.load(AllocModel.class)
                .id(modelId)
                .fetchPlan(plan -> plan.addFetchPlan(FetchPlan.BASE)
                        .add("steps", step -> step.addFetchPlan(FetchPlan.BASE)
                                .add("fromGroup", FetchPlan.INSTANCE_NAME)
                                .add("toGroup", FetchPlan.INSTANCE_NAME)
                                .add("amountMetric", FetchPlan.BASE)))
                .one();
    }

    private void saveStepOutcomes(CalcRun run, List<ModelRunResult.StepOutcome> outcomes) {
        SaveContext saveContext = new SaveContext().setDiscardSaved(true);
        for (ModelRunResult.StepOutcome outcome : outcomes) {
            CalcRunStep step = dataManager.create(CalcRunStep.class);
            step.setRun(run);
            step.setStepNo(outcome.stepNo());
            step.setStepName(outcome.stepName());
            step.setStatus(outcome.status());
            step.setDonorsCnt(outcome.donors());
            step.setReceiversCnt(outcome.receivers());
            step.setAmountSource(outcome.amountSource());
            step.setAmountAllocated(outcome.amountAllocated());
            step.setAmountUnallocated(outcome.amountUnallocated());
            step.setDurationMs(outcome.durationMs());
            step.setMessage(outcome.message());
            saveContext.saving(step);
        }
        dataManager.save(saveContext);
    }

    private BigDecimal sum(String sql, MapSqlParameterSource params) {
        BigDecimal value = jdbc.queryForObject(sql, params, BigDecimal.class);
        return value == null ? BigDecimal.ZERO : value;
    }

    private long count(String sql, MapSqlParameterSource params) {
        Long value = jdbc.queryForObject(sql, params, Long.class);
        return value == null ? 0 : value;
    }
}
