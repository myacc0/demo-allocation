package uz.kapitalbank.allocation.view.allocresult;

import com.vaadin.flow.router.Route;
import io.jmix.flowui.model.CollectionLoader;
import io.jmix.flowui.view.DialogMode;
import io.jmix.flowui.view.LookupComponent;
import io.jmix.flowui.view.StandardListView;
import io.jmix.flowui.view.ViewComponent;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import uz.kapitalbank.allocation.entity.AllocResult;
import uz.kapitalbank.allocation.entity.CalcRun;
import uz.kapitalbank.allocation.view.main.MainView;

@Route(value = "alloc/results", layout = MainView.class)
@ViewController(id = "AllocResult.list")
@ViewDescriptor(path = "allocResult-list-view.xml")
@LookupComponent("allocResultsDataGrid")
@DialogMode(width = "64em")
public class AllocResultListView extends StandardListView<AllocResult> {

    @ViewComponent
    private CollectionLoader<AllocResult> allocResultsDl;

    /**
     * Limits the list to the rows written by the run.
     */
    public void showRun(CalcRun run) {
        allocResultsDl.setParameter("runId", run.getId());
        allocResultsDl.load();
    }
}
