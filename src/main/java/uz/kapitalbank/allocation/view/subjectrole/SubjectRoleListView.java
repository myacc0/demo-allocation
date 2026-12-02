package uz.kapitalbank.allocation.view.subjectrole;

import com.vaadin.flow.router.Route;
import io.jmix.flowui.view.DialogMode;
import io.jmix.flowui.view.LookupComponent;
import io.jmix.flowui.view.StandardListView;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import uz.kapitalbank.allocation.entity.SubjectRole;
import uz.kapitalbank.allocation.view.main.MainView;

@Route(value = "alloc/subject-roles", layout = MainView.class)
@ViewController(id = "SubjectRole.list")
@ViewDescriptor(path = "subjectRole-list-view.xml")
@LookupComponent("subjectRolesDataGrid")
@DialogMode(width = "64em")
public class SubjectRoleListView extends StandardListView<SubjectRole> {
}
