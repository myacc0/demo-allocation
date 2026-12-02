package uz.kapitalbank.allocation.metric;

import io.jmix.core.FetchPlan;
import io.jmix.core.Messages;
import io.jmix.core.SaveContext;
import io.jmix.core.UnconstrainedDataManager;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;
import uz.kapitalbank.allocation.entity.AllocObject;
import uz.kapitalbank.allocation.entity.CalcKind;
import uz.kapitalbank.allocation.entity.CalcRun;
import uz.kapitalbank.allocation.entity.Metric;
import uz.kapitalbank.allocation.entity.MetricGrain;
import uz.kapitalbank.allocation.entity.MetricValue;
import uz.kapitalbank.allocation.entity.ObjectGroup;
import uz.kapitalbank.allocation.integration.DataSourceCatalog;
import uz.kapitalbank.allocation.integration.SqlQuery;
import uz.kapitalbank.allocation.integration.SqlQueryException;
import uz.kapitalbank.allocation.integration.SqlQueryResult;
import uz.kapitalbank.allocation.integration.SqlQueryRunner;
import uz.kapitalbank.allocation.service.ObjectGroupHierarchy;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Date;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.IsoFields;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Calculates metric values for a period: runs the metric query in the StarRocks DWH or evaluates its formula.
 */
@Service
public class MetricCalculator {

    public static final int PREVIEW_ROWS = 100;
    private static final int VALUE_SCALE = 6;
    private static final int SAVE_BATCH = 1000;
    private static final String OBJECT_CODE = "object_code";
    private static final String LINKED_OBJECT_CODE = "linked_object_code";
    private static final String SUBJECT_CODE = "subject_code";
    private static final String PERIOD_START = "period_start";
    private static final String VAL = "val";

    private final SqlQueryRunner sqlQueryRunner;
    private final UnconstrainedDataManager dataManager;
    private final ObjectGroupHierarchy hierarchy;
    private final MetricDependencies dependencies;
    private final Messages messages;
    private final TransactionTemplate transaction;

    @PersistenceContext
    private EntityManager entityManager;

    public MetricCalculator(SqlQueryRunner sqlQueryRunner, UnconstrainedDataManager dataManager,
                            ObjectGroupHierarchy hierarchy, MetricDependencies dependencies, Messages messages,
                            PlatformTransactionManager transactionManager) {
        this.sqlQueryRunner = sqlQueryRunner;
        this.dataManager = dataManager;
        this.hierarchy = hierarchy;
        this.dependencies = dependencies;
        this.messages = messages;
        this.transaction = new TransactionTemplate(transactionManager);
    }

    /**
     * Calculates the metric without saving anything; a formula uses the stored values of its operands.
     *
     * @param metric metric with its settings as edited, saved or not
     * @throws SqlQueryException     when the query fails or lacks the columns required by the granularity
     * @throws MetricConfigException when the metric settings do not allow a calculation
     */
    public MetricCalcResult test(Metric metric, LocalDate periodStart, LocalDate periodEnd) {
        return compute(metric, periodStart, periodEnd, SqlQuery.CHECK_TIMEOUT).result;
    }

    /**
     * Calculates the metric and replaces its values for the period; formula operands are recalculated first.
     *
     * @param run run the values are attributed to
     * @throws SqlQueryException     when the query fails or lacks the columns required by the granularity
     * @throws MetricConfigException when the metric settings do not allow a calculation
     */
    public MetricCalcResult calculate(Metric metric, LocalDate periodStart, LocalDate periodEnd, @Nullable CalcRun run) {
        Metric reloaded = reload(metric.getId());
        for (Metric dependency : dependencies.calculationOrder(reloaded)) {
            computeAndSave(reload(dependency.getId()), periodStart, periodEnd, run);
        }
        return computeAndSave(reloaded, periodStart, periodEnd, run);
    }

    private MetricCalcResult computeAndSave(Metric metric, LocalDate periodStart, LocalDate periodEnd,
                                            @Nullable CalcRun run) {
        Computation computation = compute(metric, periodStart, periodEnd, SqlQuery.RUN_TIMEOUT);
        transaction.executeWithoutResult(status -> {
            entityManager.createQuery("delete from MetricValue e where e.metric.id = :metricId"
                            + " and e.periodStart >= :periodStart and e.periodStart <= :periodEnd")
                    .setParameter("metricId", metric.getId())
                    .setParameter("periodStart", periodStart)
                    .setParameter("periodEnd", periodEnd)
                    .executeUpdate();
            List<ValueRow> values = computation.values;
            for (int from = 0; from < values.size(); from += SAVE_BATCH) {
                SaveContext saveContext = new SaveContext().setDiscardSaved(true);
                for (ValueRow row : values.subList(from, Math.min(from + SAVE_BATCH, values.size()))) {
                    saveContext.saving(toEntity(metric, row, run));
                }
                dataManager.save(saveContext);
            }
        });
        return computation.result;
    }

    private MetricValue toEntity(Metric metric, ValueRow row, @Nullable CalcRun run) {
        MetricValue value = dataManager.create(MetricValue.class);
        value.setMetric(metric);
        value.setPeriodStart(row.periodStart);
        value.setPeriodEnd(row.periodEnd);
        value.setAllocObject(row.objectId == null ? null : dataManager.getReference(AllocObject.class, row.objectId));
        value.setLinkedObject(row.linkedObjectId == null ? null
                : dataManager.getReference(AllocObject.class, row.linkedObjectId));
        value.setSubjectCode(row.subjectCode);
        value.setVal(row.val);
        value.setRun(run);
        return value;
    }

    private Computation compute(Metric metric, LocalDate periodStart, LocalDate periodEnd, Duration timeout) {
        if (metric.getCalcPeriod() == null || metric.getGrain() == null || metric.getCalcKind() == null) {
            throw new MetricConfigException(message("settingsIncomplete"));
        }
        return metric.getCalcKind() == CalcKind.FORMULA
                ? computeFormula(metric, periodStart, periodEnd)
                : computeScript(metric, periodStart, periodEnd, timeout);
    }

    private Computation computeScript(Metric metric, LocalDate periodStart, LocalDate periodEnd, Duration timeout) {
        if (!StringUtils.hasText(metric.getValueSql())) {
            throw new MetricConfigException(message("sqlRequired"));
        }
        MetricGrain grain = metric.getGrain();
        CodeIndex objects = needsObject(grain) ? codeIndex(metric.getObjectGroup(), "objectGroupRequired") : null;
        CodeIndex linkedObjects = grain == MetricGrain.LINK
                ? codeIndex(metric.getLinkedGroup(), "linkedGroupRequired") : null;
        Map<String, Object> parameters = new HashMap<>();
        parameters.put(PERIOD_START, periodStart);
        parameters.put("period_end", periodEnd);
        SqlQueryResult result = sqlQueryRunner.run(new SqlQuery(DataSourceCatalog.STARROCKS_SOURCE,
                metric.getValueSql(), parameters, timeout, 0));
        requireColumns(result, grain);

        String truncUnit = metric.getCalcPeriod().getTruncUnit();
        List<ValueRow> values = new ArrayList<>();
        List<MetricCalcResult.PreviewRow> rejected = new ArrayList<>();
        List<MetricCalcResult.PreviewRow> accepted = new ArrayList<>();
        Set<List<Object>> seenKeys = new HashSet<>();
        int errors = 0;
        for (Map<String, Object> row : result.rows()) {
            String objectCode = text(row.get(OBJECT_CODE));
            String linkedCode = text(row.get(LINKED_OBJECT_CODE));
            String subjectCode = text(row.get(SUBJECT_CODE));
            LocalDate rowPeriod = null;
            BigDecimal value = null;
            String error = null;
            UUID objectId = null;
            UUID linkedObjectId = null;
            try {
                rowPeriod = date(row.get(PERIOD_START));
                value = number(row.get(VAL));
            } catch (DateTimeParseException | NumberFormatException e) {
                error = message("rowBadValue");
            }
            if (error == null && rowPeriod == null) {
                error = message("rowNoPeriod");
            }
            if (error == null && (rowPeriod.isBefore(periodStart) || rowPeriod.isAfter(periodEnd))) {
                error = message("rowOutsidePeriod");
            }
            if (error == null && objects != null) {
                objectId = objects.idByCode.get(objectCode);
                error = objects.error(objectCode, messages, "rowObject");
            }
            if (error == null && linkedObjects != null) {
                linkedObjectId = linkedObjects.idByCode.get(linkedCode);
                error = linkedObjects.error(linkedCode, messages, "rowLinkedObject");
            }
            if (error == null && grain == MetricGrain.SUBJECT && !StringUtils.hasText(subjectCode)) {
                error = message("rowNoSubject");
            }
            if (error == null && !seenKeys.add(Arrays.asList(objectId, linkedObjectId,
                    grain == MetricGrain.SUBJECT ? subjectCode : null, rowPeriod))) {
                error = message("rowDuplicate");
            }
            MetricCalcResult.PreviewRow preview = new MetricCalcResult.PreviewRow(objectCode, linkedCode,
                    grain == MetricGrain.SUBJECT ? subjectCode : null, rowPeriod, value, error);
            if (error != null) {
                errors++;
                addPreview(rejected, preview);
                continue;
            }
            addPreview(accepted, preview);
            values.add(new ValueRow(objectId, linkedObjectId, grain == MetricGrain.SUBJECT ? subjectCode : null,
                    rowPeriod, periodEnd(rowPeriod, truncUnit), scale(value)));
        }
        return new Computation(values, new MetricCalcResult(result.rows().size(), values.size(), errors,
                mergePreview(rejected, accepted), result.executedSql()));
    }

    private Computation computeFormula(Metric metric, LocalDate periodStart, LocalDate periodEnd) {
        Map<String, Metric> operands = dependencies.resolve(metric);
        FormulaExpression expression = FormulaExpression.parse(metric.getFormula());
        Map<List<Object>, Map<String, BigDecimal>> valuesByKey = new LinkedHashMap<>();
        Map<List<Object>, MetricValue> sampleByKey = new HashMap<>();
        for (Map.Entry<String, Metric> operand : operands.entrySet()) {
            for (MetricValue value : storedValues(operand.getValue(), periodStart, periodEnd)) {
                List<Object> key = Arrays.asList(idOf(value.getAllocObject()), idOf(value.getLinkedObject()),
                        value.getSubjectCode(), value.getPeriodStart());
                valuesByKey.computeIfAbsent(key, k -> new HashMap<>()).put(operand.getKey(), value.getVal());
                sampleByKey.putIfAbsent(key, value);
            }
        }
        String truncUnit = metric.getCalcPeriod().getTruncUnit();
        List<ValueRow> values = new ArrayList<>();
        List<MetricCalcResult.PreviewRow> rejected = new ArrayList<>();
        List<MetricCalcResult.PreviewRow> accepted = new ArrayList<>();
        int errors = 0;
        for (Map.Entry<List<Object>, Map<String, BigDecimal>> entry : valuesByKey.entrySet()) {
            MetricValue sample = sampleByKey.get(entry.getKey());
            BigDecimal value = expression.evaluate(entry.getValue());
            MetricCalcResult.PreviewRow preview = new MetricCalcResult.PreviewRow(codeOf(sample.getAllocObject()),
                    codeOf(sample.getLinkedObject()), sample.getSubjectCode(), sample.getPeriodStart(), scale(value),
                    value == null ? message("rowNoResult") : null);
            if (value == null) {
                errors++;
                addPreview(rejected, preview);
                continue;
            }
            addPreview(accepted, preview);
            values.add(new ValueRow(idOf(sample.getAllocObject()), idOf(sample.getLinkedObject()),
                    sample.getSubjectCode(), sample.getPeriodStart(),
                    periodEnd(sample.getPeriodStart(), truncUnit), scale(value)));
        }
        return new Computation(values, new MetricCalcResult(valuesByKey.size(), values.size(), errors,
                mergePreview(rejected, accepted), null));
    }

    private List<MetricValue> storedValues(Metric metric, LocalDate periodStart, LocalDate periodEnd) {
        return dataManager.load(MetricValue.class)
                .query("select e from MetricValue e where e.metric = :metric"
                        + " and e.periodStart >= :periodStart and e.periodStart <= :periodEnd")
                .parameter("metric", metric)
                .parameter("periodStart", periodStart)
                .parameter("periodEnd", periodEnd)
                .fetchPlan(plan -> plan.addFetchPlan(FetchPlan.BASE)
                        .add("allocObject", FetchPlan.BASE)
                        .add("linkedObject", FetchPlan.BASE))
                .list();
    }

    private Metric reload(UUID metricId) {
        return dataManager.load(Metric.class)
                .id(metricId)
                .fetchPlan(plan -> plan.addFetchPlan(FetchPlan.BASE)
                        .add("calcPeriod", FetchPlan.BASE)
                        .add("valueType", FetchPlan.BASE)
                        .add("objectGroup", FetchPlan.INSTANCE_NAME)
                        .add("linkedGroup", FetchPlan.INSTANCE_NAME))
                .one();
    }

    private CodeIndex codeIndex(@Nullable ObjectGroup group, String missingGroupKey) {
        if (group == null) {
            throw new MetricConfigException(message(missingGroupKey));
        }
        CodeIndex index = new CodeIndex();
        dataManager.loadValues("select e.objectCode, e.id from AllocObject e where e.objectGroup.id in :groupIds")
                .properties("code", "id")
                .parameter("groupIds", hierarchy.withDescendants(group.getId()))
                .list()
                .forEach(row -> {
                    String code = row.getValue("code");
                    if (index.idByCode.putIfAbsent(code, row.getValue("id")) != null) {
                        index.ambiguous.add(code);
                    }
                });
        return index;
    }

    private void requireColumns(SqlQueryResult result, MetricGrain grain) {
        Set<String> required = new LinkedHashSet<>();
        if (needsObject(grain)) {
            required.add(OBJECT_CODE);
        }
        if (grain == MetricGrain.LINK) {
            required.add(LINKED_OBJECT_CODE);
        }
        if (grain == MetricGrain.SUBJECT) {
            required.add(SUBJECT_CODE);
        }
        required.add(PERIOD_START);
        required.add(VAL);
        List<String> missing = required.stream().filter(column -> !result.columns().contains(column)).toList();
        if (!missing.isEmpty()) {
            throw new SqlQueryException(message("columnsMissing", String.join(", ", missing)));
        }
    }

    private static boolean needsObject(MetricGrain grain) {
        return grain == MetricGrain.OBJECT || grain == MetricGrain.LINK;
    }

    private static LocalDate periodEnd(LocalDate periodStart, String truncUnit) {
        return switch (truncUnit.toLowerCase(Locale.ROOT)) {
            case "month" -> periodStart.with(TemporalAdjusters.lastDayOfMonth());
            case "quarter" -> periodStart.with(IsoFields.DAY_OF_QUARTER, 1).plusMonths(3).minusDays(1);
            case "year" -> periodStart.with(TemporalAdjusters.lastDayOfYear());
            default -> periodStart;
        };
    }

    private static void addPreview(List<MetricCalcResult.PreviewRow> rows, MetricCalcResult.PreviewRow row) {
        if (rows.size() < PREVIEW_ROWS) {
            rows.add(row);
        }
    }

    private static List<MetricCalcResult.PreviewRow> mergePreview(List<MetricCalcResult.PreviewRow> rejected,
                                                                  List<MetricCalcResult.PreviewRow> accepted) {
        List<MetricCalcResult.PreviewRow> preview = new ArrayList<>(rejected);
        preview.addAll(accepted.subList(0, Math.min(accepted.size(), PREVIEW_ROWS - rejected.size())));
        return preview;
    }

    @Nullable
    private static BigDecimal scale(@Nullable BigDecimal value) {
        return value == null ? null : value.setScale(VALUE_SCALE, RoundingMode.HALF_UP);
    }

    @Nullable
    private static UUID idOf(@Nullable AllocObject object) {
        return object == null ? null : object.getId();
    }

    @Nullable
    private static String codeOf(@Nullable AllocObject object) {
        return object == null ? null : object.getObjectCode();
    }

    @Nullable
    private static String text(@Nullable Object value) {
        return value == null ? null : value.toString().trim();
    }

    @Nullable
    private static BigDecimal number(@Nullable Object value) {
        if (value == null) {
            return null;
        }
        return value instanceof BigDecimal decimal ? decimal : new BigDecimal(value.toString().trim());
    }

    @Nullable
    private static LocalDate date(@Nullable Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof LocalDate localDate) {
            return localDate;
        }
        if (value instanceof Date sqlDate) {
            return sqlDate.toLocalDate();
        }
        String text = value.toString().trim();
        return LocalDate.parse(text.length() > 10 ? text.substring(0, 10) : text);
    }

    private String message(String key, Object... args) {
        return messages.formatMessage(MetricCalculator.class, key, args);
    }

    private record ValueRow(@Nullable UUID objectId, @Nullable UUID linkedObjectId, @Nullable String subjectCode,
                            LocalDate periodStart, LocalDate periodEnd, @Nullable BigDecimal val) {
    }

    private record Computation(List<ValueRow> values, MetricCalcResult result) {
    }

    private static final class CodeIndex {
        private final Map<String, UUID> idByCode = new HashMap<>();
        private final Set<String> ambiguous = new HashSet<>();

        @Nullable
        String error(@Nullable String code, Messages messages, String keyPrefix) {
            if (code == null || !idByCode.containsKey(code)) {
                return messages.getMessage(MetricCalculator.class, keyPrefix + "Unknown");
            }
            return ambiguous.contains(code) ? messages.getMessage(MetricCalculator.class, keyPrefix + "Ambiguous") : null;
        }
    }
}
