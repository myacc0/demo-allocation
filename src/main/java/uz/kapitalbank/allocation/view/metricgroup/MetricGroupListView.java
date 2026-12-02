package uz.kapitalbank.allocation.view.metricgroup;

import com.vaadin.flow.router.Route;
import io.jmix.flowui.view.DialogMode;
import io.jmix.flowui.view.LookupComponent;
import io.jmix.flowui.view.StandardListView;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import uz.kapitalbank.allocation.entity.MetricGroup;
import uz.kapitalbank.allocation.view.main.MainView;

@Route(value = "alloc/metric-groups", layout = MainView.class)
@ViewController(id = "MetricGroup.list")
@ViewDescriptor(path = "metricGroup-list-view.xml")
@LookupComponent("metricGroupsDataGrid")
@DialogMode(width = "64em")
public class MetricGroupListView extends StandardListView<MetricGroup> {
}
