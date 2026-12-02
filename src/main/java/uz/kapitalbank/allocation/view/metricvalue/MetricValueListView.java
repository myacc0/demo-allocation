package uz.kapitalbank.allocation.view.metricvalue;

import com.vaadin.flow.router.Route;
import io.jmix.flowui.view.DialogMode;
import io.jmix.flowui.view.LookupComponent;
import io.jmix.flowui.view.StandardListView;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import uz.kapitalbank.allocation.entity.MetricValue;
import uz.kapitalbank.allocation.view.main.MainView;

@Route(value = "alloc/metric-values", layout = MainView.class)
@ViewController(id = "MetricValue.list")
@ViewDescriptor(path = "metricValue-list-view.xml")
@LookupComponent("metricValuesDataGrid")
@DialogMode(width = "64em")
public class MetricValueListView extends StandardListView<MetricValue> {
}
