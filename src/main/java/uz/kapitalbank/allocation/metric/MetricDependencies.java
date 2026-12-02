package uz.kapitalbank.allocation.metric;

import io.jmix.core.Messages;
import io.jmix.core.UnconstrainedDataManager;
import org.springframework.stereotype.Service;
import uz.kapitalbank.allocation.entity.CalcKind;
import uz.kapitalbank.allocation.entity.Metric;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Resolves and validates the metrics a formula metric refers to.
 */
@Service
public class MetricDependencies {

    private final UnconstrainedDataManager dataManager;
    private final Messages messages;

    public MetricDependencies(UnconstrainedDataManager dataManager, Messages messages) {
        this.dataManager = dataManager;
        this.messages = messages;
    }

    /**
     * @return metrics referred to by the formula of the metric, by code
     * @throws MetricConfigException when the formula is invalid, refers to an unknown metric,
     *                               to a metric of another granularity or to itself through a cycle
     */
    public Map<String, Metric> resolve(Metric metric) {
        Map<String, Metric> direct = directDependencies(metric);
        checkNoCycle(metric, new LinkedHashSet<>(List.of(metric.getMetricCode())));
        return direct;
    }

    /**
     * @return formula metrics the metric depends on, directly or not, ordered so that each one follows its own dependencies
     */
    public List<Metric> calculationOrder(Metric metric) {
        resolve(metric);
        List<Metric> order = new ArrayList<>();
        collect(metric, order);
        order.remove(order.size() - 1);
        return order;
    }

    /**
     * @return codes of formula metrics that refer to the metric code
     */
    public List<String> dependentCodes(String metricCode) {
        return dataManager.load(Metric.class)
                .query("select e from Metric e where e.calcKind = :kind")
                .parameter("kind", CalcKind.FORMULA.getId())
                .list()
                .stream()
                .filter(metric -> refersTo(metric, metricCode))
                .map(Metric::getMetricCode)
                .toList();
    }

    private static boolean refersTo(Metric formulaMetric, String metricCode) {
        try {
            return FormulaExpression.parse(formulaMetric.getFormula()).metricCodes().contains(metricCode);
        } catch (FormulaSyntaxException e) {
            return false;
        }
    }

    private void collect(Metric metric, List<Metric> order) {
        if (metric.getCalcKind() == CalcKind.FORMULA) {
            directDependencies(metric).values().forEach(dependency -> collect(dependency, order));
        }
        if (order.stream().noneMatch(added -> Objects.equals(added.getMetricCode(), metric.getMetricCode()))) {
            order.add(metric);
        }
    }

    private void checkNoCycle(Metric metric, Set<String> path) {
        if (metric.getCalcKind() != CalcKind.FORMULA) {
            return;
        }
        for (Metric dependency : directDependencies(metric).values()) {
            if (!path.add(dependency.getMetricCode())) {
                throw new MetricConfigException(message("formulaCycle", String.join(" → ", path)
                        + " → " + dependency.getMetricCode()));
            }
            checkNoCycle(dependency, path);
            path.remove(dependency.getMetricCode());
        }
    }

    private Map<String, Metric> directDependencies(Metric metric) {
        if (metric.getCalcKind() != CalcKind.FORMULA) {
            return Map.of();
        }
        FormulaExpression expression;
        try {
            expression = FormulaExpression.parse(metric.getFormula());
        } catch (FormulaSyntaxException e) {
            throw new MetricConfigException(message("formulaSyntax", e.getPosition()));
        }
        if (expression.metricCodes().isEmpty()) {
            throw new MetricConfigException(message("formulaNoMetrics"));
        }
        Map<String, Metric> dependencies = new LinkedHashMap<>();
        for (String code : expression.metricCodes()) {
            Metric dependency = dataManager.load(Metric.class)
                    .query("select e from Metric e where e.metricCode = :code")
                    .parameter("code", code)
                    .optional()
                    .orElseThrow(() -> new MetricConfigException(message("formulaUnknownMetric", code)));
            if (dependency.getGrain() != metric.getGrain()) {
                throw new MetricConfigException(message("formulaGrainMismatch", code));
            }
            dependencies.put(code, dependency);
        }
        return dependencies;
    }

    private String message(String key, Object... args) {
        return messages.formatMessage(MetricDependencies.class, key, args);
    }
}
