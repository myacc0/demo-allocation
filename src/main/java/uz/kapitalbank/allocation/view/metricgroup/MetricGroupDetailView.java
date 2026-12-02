package uz.kapitalbank.allocation.view.metricgroup;

import com.vaadin.flow.router.Route;
import io.jmix.flowui.view.EditedEntityContainer;
import io.jmix.core.DataManager;
import io.jmix.flowui.view.MessageBundle;
import io.jmix.flowui.view.StandardDetailView;
import io.jmix.flowui.view.Subscribe;
import io.jmix.flowui.view.ViewComponent;
import org.springframework.beans.factory.annotation.Autowired;
import uz.kapitalbank.allocation.view.FormChecks;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import uz.kapitalbank.allocation.entity.MetricGroup;
import uz.kapitalbank.allocation.view.main.MainView;

@Route(value = "alloc/metric-groups/:id", layout = MainView.class)
@ViewController(id = "MetricGroup.detail")
@ViewDescriptor(path = "metricGroup-detail-view.xml")
@EditedEntityContainer("metricGroupDc")
public class MetricGroupDetailView extends StandardDetailView<MetricGroup> {

    private static final int MAX_DEPTH = 100;

    @ViewComponent
    private MessageBundle messageBundle;

    @Autowired
    private DataManager dataManager;

    @Subscribe
    public void onValidation(final ValidationEvent event) {
        MetricGroup group = getEditedEntity();
        if (FormChecks.endsBeforeStart(group.getStartDate(), group.getEndDate())) {
            event.getErrors().add(messageBundle.getMessage("endBeforeStart"));
        }
        if (isOwnAncestor(group)) {
            event.getErrors().add(messageBundle.getMessage("parentCycle"));
        }
    }

    private boolean isOwnAncestor(MetricGroup group) {
        MetricGroup current = group.getParent();
        int depth = 0;
        while (current != null && depth++ < MAX_DEPTH) {
            if (current.equals(group)) {
                return true;
            }
            current = dataManager.load(MetricGroup.class).id(current.getId()).one().getParent();
        }
        return false;
    }
}
