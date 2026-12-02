package uz.kapitalbank.allocation.run;

import io.jmix.core.FetchPlan;
import io.jmix.core.TimeSource;
import io.jmix.core.UnconstrainedDataManager;
import io.jmix.core.security.Authenticated;
import org.jspecify.annotations.Nullable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import uz.kapitalbank.allocation.entity.AllocModel;
import uz.kapitalbank.allocation.entity.CalcRun;
import uz.kapitalbank.allocation.entity.Metric;
import uz.kapitalbank.allocation.entity.ModelStatus;
import uz.kapitalbank.allocation.entity.ObjectGroup;
import uz.kapitalbank.allocation.entity.RunKind;
import uz.kapitalbank.allocation.entity.RunStatus;
import uz.kapitalbank.allocation.entity.TriggerType;

import javax.sql.DataSource;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Queue of calculation runs: every run is recorded as queued first and executed later by {@link CalcRunWorker}.
 */
@Service
public class CalcRunQueue {

    public static final String SCHEDULER_USER = "system";

    private static final String CLAIM_NEXT = """
            UPDATE alloc.calc_run SET status = 'RUNNING', started_at = ?, version = version + 1
            WHERE id = (SELECT r.id
                        FROM alloc.calc_run r
                        WHERE r.status = 'QUEUED'
                          AND NOT EXISTS (SELECT 1 FROM alloc.calc_run x
                                          WHERE x.status = 'RUNNING'
                                            AND (x.object_group_id = r.object_group_id
                                                 OR x.metric_id = r.metric_id
                                                 OR x.model_id = r.model_id))
                        ORDER BY r.queued_at
                        FOR UPDATE OF r SKIP LOCKED
                        LIMIT 1)
            RETURNING id""";

    private final UnconstrainedDataManager dataManager;
    private final TimeSource timeSource;
    private final JdbcTemplate jdbcTemplate;

    public CalcRunQueue(UnconstrainedDataManager dataManager, TimeSource timeSource, DataSource dataSource) {
        this.dataManager = dataManager;
        this.timeSource = timeSource;
        this.jdbcTemplate = new JdbcTemplate(dataSource);
    }

    /**
     * Queues a load of an automatic object group.
     *
     * @return the new run, or the run of this group that is already queued or running
     */
    public CalcRun enqueueObjectLoad(ObjectGroup group, TriggerType triggerType, String startedBy) {
        Optional<CalcRun> active = dataManager.load(CalcRun.class)
                .query("select e from CalcRun e where e.objectGroup = :group and e.status in :statuses order by e.queuedAt")
                .parameter("group", group)
                .parameter("statuses", List.of(RunStatus.QUEUED.getId(), RunStatus.RUNNING.getId()))
                .maxResults(1)
                .optional();
        if (active.isPresent()) {
            return active.get();
        }
        CalcRun run = dataManager.create(CalcRun.class);
        run.setRunKind(RunKind.OBJECT_LOAD);
        run.setObjectGroup(group);
        run.setStatus(RunStatus.QUEUED);
        run.setTriggerType(triggerType);
        run.setStartedBy(startedBy);
        run.setQueuedAt(timeSource.now().toOffsetDateTime());
        return dataManager.save(run);
    }

    /**
     * Queues a calculation of the metric for the period.
     *
     * @return the new run, or the run of this metric for the same period that is already queued or running
     */
    public CalcRun enqueueMetric(Metric metric, LocalDate periodStart, LocalDate periodEnd,
                                 TriggerType triggerType, String startedBy) {
        Optional<CalcRun> active = dataManager.load(CalcRun.class)
                .query("select e from CalcRun e where e.metric = :metric and e.periodStart = :periodStart"
                        + " and e.status in :statuses order by e.queuedAt")
                .parameter("metric", metric)
                .parameter("periodStart", periodStart)
                .parameter("statuses", List.of(RunStatus.QUEUED.getId(), RunStatus.RUNNING.getId()))
                .maxResults(1)
                .optional();
        if (active.isPresent()) {
            return active.get();
        }
        CalcRun run = dataManager.create(CalcRun.class);
        run.setRunKind(RunKind.METRIC);
        run.setMetric(metric);
        run.setPeriodStart(periodStart);
        run.setPeriodEnd(periodEnd);
        run.setStatus(RunStatus.QUEUED);
        run.setTriggerType(triggerType);
        run.setStartedBy(startedBy);
        run.setQueuedAt(timeSource.now().toOffsetDateTime());
        return dataManager.save(run);
    }

    /**
     * Queues a calculation of the model for the period.
     *
     * @return the new run, or the run of this model for the same period that is already queued or running
     */
    public CalcRun enqueueModel(AllocModel model, LocalDate periodStart, LocalDate periodEnd,
                                TriggerType triggerType, String startedBy) {
        Optional<CalcRun> active = dataManager.load(CalcRun.class)
                .query("select e from CalcRun e where e.model = :model and e.periodStart = :periodStart"
                        + " and e.status in :statuses order by e.queuedAt")
                .parameter("model", model)
                .parameter("periodStart", periodStart)
                .parameter("statuses", List.of(RunStatus.QUEUED.getId(), RunStatus.RUNNING.getId()))
                .maxResults(1)
                .optional();
        if (active.isPresent()) {
            return active.get();
        }
        CalcRun run = dataManager.create(CalcRun.class);
        run.setRunKind(RunKind.MODEL);
        run.setModel(model);
        run.setPeriodStart(periodStart);
        run.setPeriodEnd(periodEnd);
        run.setStatus(RunStatus.QUEUED);
        run.setTriggerType(triggerType);
        run.setStartedBy(startedBy);
        run.setQueuedAt(timeSource.now().toOffsetDateTime());
        return dataManager.save(run);
    }

    /**
     * Queues a scheduled calculation of an active model for the previous month; does nothing for other models.
     */
    @Authenticated
    public void enqueueScheduledModel(UUID modelId) {
        LocalDate periodStart = timeSource.now().toLocalDate().minusMonths(1).withDayOfMonth(1);
        dataManager.load(AllocModel.class).id(modelId).optional()
                .filter(model -> model.getStatus() == ModelStatus.ACTIVE)
                .ifPresent(model -> enqueueModel(model, periodStart,
                        periodStart.plusMonths(1).minusDays(1), TriggerType.SCHEDULE, SCHEDULER_USER));
    }

    /**
     * Queues a scheduled load of the group; does nothing when the group no longer exists.
     */
    @Authenticated
    public void enqueueScheduledObjectLoad(UUID groupId) {
        dataManager.load(ObjectGroup.class).id(groupId).optional()
                .ifPresent(group -> enqueueObjectLoad(group, TriggerType.SCHEDULE, SCHEDULER_USER));
    }

    /**
     * Queues a scheduled calculation of an active metric for the previous month; does nothing for other metrics.
     */
    @Authenticated
    public void enqueueScheduledMetric(UUID metricId) {
        LocalDate periodStart = timeSource.now().toLocalDate().minusMonths(1).withDayOfMonth(1);
        dataManager.load(Metric.class).id(metricId).optional()
                .filter(metric -> Boolean.TRUE.equals(metric.getActive()))
                .ifPresent(metric -> enqueueMetric(metric, periodStart,
                        periodStart.plusMonths(1).minusDays(1), TriggerType.SCHEDULE, SCHEDULER_USER));
    }

    /**
     * Writes a finished check of the group load query to the journal.
     */
    public void recordObjectLoadTest(ObjectGroup group, String startedBy, TestOutcome outcome) {
        CalcRun run = newTestRun(RunKind.OBJECT_LOAD, startedBy, outcome);
        run.setObjectGroup(group);
        dataManager.save(run);
    }

    /**
     * Writes a finished test calculation of the metric to the journal.
     */
    public void recordMetricTest(Metric metric, LocalDate periodStart, LocalDate periodEnd, String startedBy,
                                 TestOutcome outcome) {
        CalcRun run = newTestRun(RunKind.METRIC, startedBy, outcome);
        run.setMetric(metric);
        run.setPeriodStart(periodStart);
        run.setPeriodEnd(periodEnd);
        dataManager.save(run);
    }

    private CalcRun newTestRun(RunKind runKind, String startedBy, TestOutcome outcome) {
        OffsetDateTime now = timeSource.now().toOffsetDateTime();
        CalcRun run = dataManager.create(CalcRun.class);
        run.setRunKind(runKind);
        run.setTest(true);
        run.setStatus(outcome.errorText() == null ? RunStatus.SUCCESS : RunStatus.FAILED);
        run.setTriggerType(TriggerType.MANUAL);
        run.setStartedBy(startedBy);
        run.setQueuedAt(now);
        run.setStartedAt(now);
        run.setFinishedAt(now);
        run.setRowsTotal(outcome.rowsTotal());
        run.setRowsError(outcome.rowsError());
        run.setExecutedSql(outcome.executedSql());
        run.setErrorText(outcome.errorText());
        return run;
    }

    /**
     * Takes the oldest queued run whose target is not being processed and marks it as running.
     * Concurrent callers never take the same run.
     */
    public Optional<CalcRun> claimNext() {
        List<UUID> claimed = jdbcTemplate.queryForList(CLAIM_NEXT, UUID.class, timeSource.now().toOffsetDateTime());
        if (claimed.isEmpty()) {
            return Optional.empty();
        }
        return dataManager.load(CalcRun.class).id(claimed.getFirst())
                .fetchPlan(plan -> plan.addFetchPlan(FetchPlan.BASE).add("objectGroup", FetchPlan.BASE)
                        .add("metric", FetchPlan.BASE)
                        .add("model", FetchPlan.BASE))
                .optional();
    }

    public void finish(CalcRun run, RunStatus status, @Nullable String errorText) {
        run.setStatus(status);
        run.setErrorText(errorText);
        run.setFinishedAt(timeSource.now().toOffsetDateTime());
        dataManager.save(run);
    }

    /**
     * Fails the runs left in the running state by a stopped application.
     */
    public int failInterrupted(String errorText) {
        List<CalcRun> interrupted = dataManager.load(CalcRun.class)
                .query("select e from CalcRun e where e.status = :status")
                .parameter("status", RunStatus.RUNNING.getId())
                .list();
        interrupted.forEach(run -> finish(run, RunStatus.FAILED, errorText));
        return interrupted.size();
    }
}
