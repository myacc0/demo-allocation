package uz.kapitalbank.allocation.view.starrockssync;

import com.vaadin.flow.router.Route;
import io.jmix.flowui.view.*;
import uz.kapitalbank.allocation.entity.starrockssync.TableSynchronizer;
import uz.kapitalbank.allocation.view.main.MainView;


@Route(value = "table-synchronizers", layout = MainView.class)
@ViewController(id = "alloc_TableSynchronizer.list")
@ViewDescriptor(path = "table-synchronizer-list-view.xml")
@LookupComponent("tableSynchronizersDataGrid")
@DialogMode(width = "64em")
public class TableSynchronizerListView extends StandardListView<TableSynchronizer> {
}