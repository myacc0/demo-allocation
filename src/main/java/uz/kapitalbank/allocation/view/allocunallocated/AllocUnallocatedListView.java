package uz.kapitalbank.allocation.view.allocunallocated;

import com.vaadin.flow.router.Route;
import io.jmix.flowui.model.CollectionLoader;
import io.jmix.flowui.view.DialogMode;
import io.jmix.flowui.view.LookupComponent;
import io.jmix.flowui.view.StandardListView;
import io.jmix.flowui.view.ViewComponent;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import uz.kapitalbank.allocation.entity.AllocUnallocated;
import uz.kapitalbank.allocation.entity.CalcRun;
import uz.kapitalbank.allocation.view.main.MainView;

@Route(value = "alloc/unallocated", layout = MainView.class)
@ViewController(id = "AllocUnallocated.list")
@ViewDescriptor(path = "allocUnallocated-list-view.xml")
@LookupComponent("allocUnallocatedsDataGrid")
@DialogMode(width = "64em")
public class AllocUnallocatedListView extends StandardListView<AllocUnallocated> {

    @ViewComponent
    private CollectionLoader<AllocUnallocated> allocUnallocatedsDl;

    /**
     * Limits the list to the rows written by the run.
     */
    public void showRun(CalcRun run) {
        allocUnallocatedsDl.setParameter("runId", run.getId());
        allocUnallocatedsDl.load();
    }
}
