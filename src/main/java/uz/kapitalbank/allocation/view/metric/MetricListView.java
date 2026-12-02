package uz.kapitalbank.allocation.view.metric;

import com.vaadin.flow.router.Route;
import io.jmix.core.DataManager;
import io.jmix.flowui.action.list.RemoveAction;
import io.jmix.flowui.component.grid.DataGrid;
import io.jmix.flowui.view.DialogMode;
import io.jmix.flowui.view.LookupComponent;
import io.jmix.flowui.view.StandardListView;
import io.jmix.flowui.view.Subscribe;
import io.jmix.flowui.view.ViewComponent;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import org.springframework.beans.factory.annotation.Autowired;
import uz.kapitalbank.allocation.entity.Metric;
import uz.kapitalbank.allocation.metric.MetricDependencies;
import uz.kapitalbank.allocation.view.main.MainView;

@Route(value = "alloc/metrics", layout = MainView.class)
@ViewController(id = "Metric.list")
@ViewDescriptor(path = "metric-list-view.xml")
@LookupComponent("metricsDataGrid")
@DialogMode(width = "64em")
public class MetricListView extends StandardListView<Metric> {

    @ViewComponent
    private DataGrid<Metric> metricsDataGrid;
    @ViewComponent("metricsDataGrid.removeAction")
    private RemoveAction<Metric> removeAction;

    @Autowired
    private MetricDependencies metricDependencies;
    @Autowired
    private DataManager dataManager;

    @Subscribe
    public void onInit(final InitEvent event) {
        removeAction.addEnabledRule(() -> metricsDataGrid.getSelectedItems().stream().noneMatch(this::isUsed));
    }

    private boolean isUsed(Metric metric) {
        return !metricDependencies.dependentCodes(metric.getMetricCode()).isEmpty()
                || count("select count(e) from ObjectLink e where e.weightMetric = :metric", metric) > 0
                || count("select count(e) from SubjectLink e where e.weightMetric = :metric", metric) > 0
                || count("select count(e) from MetricValue e where e.metric = :metric", metric) > 0;
    }

    private long count(String query, Metric metric) {
        return dataManager.loadValue(query, Long.class).parameter("metric", metric).one();
    }
}
