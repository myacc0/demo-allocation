package uz.kapitalbank.allocation.view.calcperiod;

import com.vaadin.flow.router.Route;
import io.jmix.flowui.view.DialogMode;
import io.jmix.flowui.view.LookupComponent;
import io.jmix.flowui.view.StandardListView;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import uz.kapitalbank.allocation.entity.CalcPeriod;
import uz.kapitalbank.allocation.view.main.MainView;

@Route(value = "alloc/metric-periods", layout = MainView.class)
@ViewController(id = "CalcPeriod.list")
@ViewDescriptor(path = "calcPeriod-list-view.xml")
@LookupComponent("calcPeriodsDataGrid")
@DialogMode(width = "64em")
public class CalcPeriodListView extends StandardListView<CalcPeriod> {
}
