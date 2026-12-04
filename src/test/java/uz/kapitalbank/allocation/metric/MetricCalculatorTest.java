package uz.kapitalbank.allocation.metric;

import io.jmix.core.DataManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import uz.kapitalbank.allocation.entity.AllocObject;
import uz.kapitalbank.allocation.entity.CalcKind;
import uz.kapitalbank.allocation.entity.CalcPeriod;
import uz.kapitalbank.allocation.entity.CalcRun;
import uz.kapitalbank.allocation.entity.FillMode;
import uz.kapitalbank.allocation.entity.Metric;
import uz.kapitalbank.allocation.entity.MetricGrain;
import uz.kapitalbank.allocation.entity.MetricGroup;
import uz.kapitalbank.allocation.entity.MetricValue;
import uz.kapitalbank.allocation.entity.MetricValueType;
import uz.kapitalbank.allocation.entity.ObjectGroup;
import uz.kapitalbank.allocation.entity.RunStatus;
import uz.kapitalbank.allocation.entity.TriggerType;
import uz.kapitalbank.allocation.integration.DataSourceCatalog;
import uz.kapitalbank.allocation.integration.SqlQuery;
import uz.kapitalbank.allocation.integration.SqlQueryException;
import uz.kapitalbank.allocation.integration.SqlQueryResult;
import uz.kapitalbank.allocation.integration.SqlQueryRunner;
import uz.kapitalbank.allocation.run.CalcRunQueue;
import uz.kapitalbank.allocation.run.CalcRunWorker;
import uz.kapitalbank.allocation.test_support.AuthenticatedAsAdmin;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest
@ExtendWith(AuthenticatedAsAdmin.class)
@ActiveProfiles("test")
class MetricCalculatorTest {

    static final LocalDate OCT_1 = LocalDate.of(2026, 10, 1);
    static final LocalDate OCT_31 = LocalDate.of(2026, 10, 31);

    @Autowired
    DataManager dataManager;
    @Autowired
    MetricCalculator calculator;
    @Autowired
    MetricDependencies dependencies;
    @Autowired
    CalcRunQueue queue;
    @Autowired
    CalcRunWorker worker;
    @MockitoBean
    SqlQueryRunner sqlQueryRunner;

    String suffix;
    MetricGroup metricGroup;
    ObjectGroup folder;
    Metric total;
    Metric part;

    @BeforeEach
    void setUp() {
        worker.processQueue();
        suffix = String.valueOf(System.nanoTime());
        metricGroup = saveMetricGroup();
        folder = saveGroup("F", null, FillMode.FOLDER);
        ObjectGroup first = saveGroup("G1", folder, FillMode.MANUAL);
        ObjectGroup second = saveGroup("G2", folder, FillMode.MANUAL);
        saveObject(first, "A");
        saveObject(first, "B");
        saveObject(second, "C");
        saveObject(first, "DUP");
        saveObject(second, "DUP");
        total = saveMetric("TOTAL_" + suffix, CalcKind.SCRIPT, "select total", null);
        part = saveMetric("PART_" + suffix, CalcKind.SCRIPT, "select part", null);
        when(sqlQueryRunner.run(any())).thenAnswer(invocation -> {
            SqlQuery query = invocation.getArgument(0);
            if (query == null) {
                return null;
            }
            return query.sql().contains("part")
                    ? result(row("A", OCT_1, 5), row("B", OCT_1, 0), row("C", OCT_1, 3))
                    : result(row("A", OCT_1, 20), row("B", OCT_1, 0), row("C", OCT_1, 12));
        });
    }

    @Test
    void scriptValuesAreMatchedToObjectsOfNestedGroups() {
        MetricCalcResult result = calculator.calculate(total, OCT_1, OCT_31, null);

        assertThat(result.rowsValid()).isEqualTo(3);
        assertThat(result.rowsError()).isZero();
        Map<String, MetricValue> values = values(total);
        assertThat(values).containsOnlyKeys("A", "B", "C");
        assertThat(values.get("A").getVal()).isEqualByComparingTo("20");
        assertThat(values.get("A").getPeriodEnd()).isEqualTo(OCT_31);
    }

    @Test
    void scriptRunsInStarRocksWithPeriodParameters() {
        calculator.test(total, OCT_1, OCT_31);

        ArgumentCaptor<SqlQuery> query = ArgumentCaptor.forClass(SqlQuery.class);
        verify(sqlQueryRunner, atLeastOnce()).run(query.capture());
        assertThat(query.getValue().dataSourceCode()).isEqualTo(DataSourceCatalog.STARROCKS_SOURCE);
        assertThat(query.getValue().parameters())
                .containsEntry("period_start", OCT_1)
                .containsEntry("period_end", OCT_31);
    }

    @Test
    void unknownAmbiguousAndDuplicateRowsAreRejected() {
        when(sqlQueryRunner.run(any())).thenReturn(result(row("A", OCT_1, 1), row("A", OCT_1, 2),
                row("NOPE", OCT_1, 3), row("DUP", OCT_1, 4), row("C", null, 5)));

        MetricCalcResult result = calculator.test(total, OCT_1, OCT_31);

        assertThat(result.rowsTotal()).isEqualTo(5);
        assertThat(result.rowsValid()).isEqualTo(1);
        assertThat(result.rowsError()).isEqualTo(4);
        assertThat(result.preview().getFirst().error()).isNotNull();
        assertThat(values(total)).isEmpty();
    }

    @Test
    void queryWithoutRequiredColumnsIsRejected() {
        when(sqlQueryRunner.run(any())).thenReturn(new SqlQueryResult(List.of("object_code", "val"), List.of(), "sql"));

        assertThatThrownBy(() -> calculator.test(total, OCT_1, OCT_31)).isInstanceOf(SqlQueryException.class);
    }

    @Test
    void recalculationReplacesValuesOfThePeriod() {
        calculator.calculate(total, OCT_1, OCT_31, null);
        when(sqlQueryRunner.run(any())).thenReturn(result(row("A", OCT_1, 99)));

        calculator.calculate(total, OCT_1, OCT_31, null);

        Map<String, MetricValue> values = values(total);
        assertThat(values).containsOnlyKeys("A");
        assertThat(values.get("A").getVal()).isEqualByComparingTo("99");
    }

    @Test
    void formulaRecalculatesOperandsAndSkipsDivisionByZero() {
        Metric share = saveMetric("SHARE_" + suffix, CalcKind.FORMULA, null,
                "{" + part.getMetricCode() + "} / {" + total.getMetricCode() + "} * 100");

        MetricCalcResult result = calculator.calculate(share, OCT_1, OCT_31, null);

        assertThat(result.rowsValid()).isEqualTo(2);
        assertThat(result.rowsError()).isEqualTo(1);
        Map<String, MetricValue> values = values(share);
        assertThat(values).containsOnlyKeys("A", "C");
        assertThat(values.get("A").getVal()).isEqualByComparingTo("25");
        assertThat(values(total)).hasSize(3);
    }

    @Test
    void formulaCycleAndUnknownMetricAreRejected() {
        Metric first = saveMetric("X_" + suffix, CalcKind.FORMULA, null, "{Y_" + suffix + "} + 1");
        Metric second = saveMetric("Y_" + suffix, CalcKind.FORMULA, null, "{X_" + suffix + "} + 1");
        Metric unknown = saveMetric("U_" + suffix, CalcKind.FORMULA, null, "{NO_SUCH_METRIC} * 2");

        assertThatThrownBy(() -> dependencies.resolve(first)).isInstanceOf(MetricConfigException.class);
        assertThatThrownBy(() -> dependencies.resolve(second)).isInstanceOf(MetricConfigException.class);
        assertThatThrownBy(() -> dependencies.resolve(unknown)).isInstanceOf(MetricConfigException.class);
        assertThat(dependencies.dependentCodes(first.getMetricCode())).containsExactly(second.getMetricCode());
    }

    @Test
    void queuedMetricRunStoresValuesWithRun() {
        CalcRun run = queue.enqueueMetric(total, OCT_1, OCT_31, TriggerType.MANUAL, "admin");

        worker.processQueue();

        CalcRun finished = dataManager.load(CalcRun.class).id(run.getId()).one();
        assertThat(finished.getStatus()).isEqualTo(RunStatus.SUCCESS);
        assertThat(finished.getRowsNew()).isEqualTo(3);
        assertThat(values(total).get("A").getRun()).isEqualTo(run);
    }

    private Map<String, MetricValue> values(Metric metric) {
        Map<String, MetricValue> values = new HashMap<>();
        dataManager.load(MetricValue.class)
                .query("select e from MetricValue e where e.metric = :metric")
                .parameter("metric", metric)
                .fetchPlan(plan -> plan.addFetchPlan("_base").add("allocObject", "_base").add("run", "_instance_name"))
                .list()
                .forEach(value -> values.put(value.getAllocObject().getObjectCode(), value));
        return values;
    }

    private Metric saveMetric(String code, CalcKind kind, String sql, String formula) {
        Metric metric = dataManager.create(Metric.class);
        metric.setMetricCode(code);
        metric.setMetricName(code);
        metric.setMetricGroup(metricGroup);
        metric.setValueType(byCode(MetricValueType.class, "COUNT"));
        metric.setCalcPeriod(byCode(CalcPeriod.class, "MONTH"));
        metric.setGrain(MetricGrain.OBJECT);
        metric.setObjectGroup(folder);
        metric.setCalcKind(kind);
        metric.setValueSql(sql);
        metric.setFormula(formula);
        return dataManager.save(metric);
    }

    private <T> T byCode(Class<T> entityClass, String code) {
        return dataManager.load(entityClass).query("e.code = :code").parameter("code", code).one();
    }

    private MetricGroup saveMetricGroup() {
        MetricGroup group = dataManager.create(MetricGroup.class);
        group.setGroupCode("MG_" + suffix);
        group.setGroupName("MG");
        return dataManager.save(group);
    }

    private ObjectGroup saveGroup(String code, ObjectGroup parent, FillMode fillMode) {
        ObjectGroup group = dataManager.create(ObjectGroup.class);
        group.setGroupCode(code + "_" + suffix);
        group.setGroupName(code);
        group.setParent(parent);
        group.setFillMode(fillMode);
        return dataManager.save(group);
    }

    private void saveObject(ObjectGroup group, String code) {
        AllocObject object = dataManager.create(AllocObject.class);
        object.setObjectGroup(group);
        object.setObjectCode(code);
        object.setObjectName(code);
        dataManager.save(object);
    }

    @SafeVarargs
    private static SqlQueryResult result(Map<String, Object>... rows) {
        return new SqlQueryResult(List.of("object_code", "period_start", "val"), List.of(rows), "sql");
    }

    private static Map<String, Object> row(String code, LocalDate periodStart, int value) {
        Map<String, Object> row = new HashMap<>();
        row.put("object_code", code);
        row.put("period_start", periodStart);
        row.put("val", BigDecimal.valueOf(value));
        return row;
    }
}
