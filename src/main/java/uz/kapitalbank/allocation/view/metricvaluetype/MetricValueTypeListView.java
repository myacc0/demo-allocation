package uz.kapitalbank.allocation.view.metricvaluetype;

import com.vaadin.flow.router.Route;
import io.jmix.flowui.view.DialogMode;
import io.jmix.flowui.view.LookupComponent;
import io.jmix.flowui.view.StandardListView;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import uz.kapitalbank.allocation.entity.MetricValueType;
import uz.kapitalbank.allocation.view.main.MainView;

@Route(value = "alloc/metric-value-types", layout = MainView.class)
@ViewController(id = "MetricValueType.list")
@ViewDescriptor(path = "metricValueType-list-view.xml")
@LookupComponent("metricValueTypesDataGrid")
@DialogMode(width = "64em")
public class MetricValueTypeListView extends StandardListView<MetricValueType> {
}
