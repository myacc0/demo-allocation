package uz.kapitalbank.allocation.view.subjectrole;

import com.vaadin.flow.router.Route;
import io.jmix.core.DataManager;
import io.jmix.flowui.view.EditedEntityContainer;
import io.jmix.flowui.view.MessageBundle;
import io.jmix.flowui.view.StandardDetailView;
import io.jmix.flowui.view.Subscribe;
import io.jmix.flowui.view.ViewComponent;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import org.springframework.beans.factory.annotation.Autowired;
import uz.kapitalbank.allocation.entity.SubjectRole;
import uz.kapitalbank.allocation.view.FormChecks;
import uz.kapitalbank.allocation.view.main.MainView;

@Route(value = "alloc/subject-roles/:id", layout = MainView.class)
@ViewController(id = "SubjectRole.detail")
@ViewDescriptor(path = "subjectRole-detail-view.xml")
@EditedEntityContainer("subjectRoleDc")
public class SubjectRoleDetailView extends StandardDetailView<SubjectRole> {

    private static final int MAX_DEPTH = 100;

    @ViewComponent
    private MessageBundle messageBundle;
    @Autowired
    private DataManager dataManager;

    @Subscribe
    public void onValidation(final ValidationEvent event) {
        SubjectRole role = getEditedEntity();
        if (isOwnAncestor(role)) {
            event.getErrors().add(messageBundle.getMessage("parentCycle"));
        }
        if (FormChecks.endsBeforeStart(role.getStartDate(), role.getEndDate())) {
            event.getErrors().add(messageBundle.getMessage("endBeforeStart"));
        }
    }

    private boolean isOwnAncestor(SubjectRole role) {
        SubjectRole current = role.getParent();
        int depth = 0;
        while (current != null && depth++ < MAX_DEPTH) {
            if (current.equals(role)) {
                return true;
            }
            current = dataManager.load(SubjectRole.class).id(current.getId()).one().getParent();
        }
        return false;
    }
}
