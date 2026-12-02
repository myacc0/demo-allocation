package uz.kapitalbank.allocation.view.calcrun;

import com.vaadin.flow.router.Route;
import uz.kapitalbank.allocation.view.StatusBadges;
import org.springframework.beans.factory.annotation.Autowired;
import io.jmix.flowui.view.Supply;
import io.jmix.core.Messages;
import com.vaadin.flow.data.renderer.Renderer;
import io.jmix.flowui.view.DialogMode;
import io.jmix.flowui.view.LookupComponent;
import io.jmix.flowui.view.StandardListView;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import uz.kapitalbank.allocation.entity.CalcRun;
import uz.kapitalbank.allocation.view.main.MainView;

@Route(value = "alloc/runs", layout = MainView.class)
@ViewController(id = "CalcRun.list")
@ViewDescriptor(path = "calcRun-list-view.xml")
@LookupComponent("calcRunsDataGrid")
@DialogMode(width = "64em")
public class CalcRunListView extends StandardListView<CalcRun> {

    @Autowired
    private Messages messages;

    @Supply(to = "calcRunsDataGrid.status", subject = "renderer")
    private Renderer<CalcRun> statusRenderer() {
        return StatusBadges.renderer(messages, CalcRun::getStatus);
    }
}
