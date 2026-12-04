package uz.kapitalbank.allocation.view.catalog;

import com.vaadin.flow.router.Route;
import io.jmix.flowui.view.*;
import uz.kapitalbank.allocation.entity.orgstructure.OrgStructureEmployee;
import uz.kapitalbank.allocation.view.main.MainView;


@Route(value = "org-structure-employees", layout = MainView.class)
@ViewController(id = "alloc_OrgStructureEmployee.list")
@ViewDescriptor(path = "org-structure-employee-list-view.xml")
@LookupComponent("orgStructureEmployeesDataGrid")
@DialogMode(width = "64em")
public class OrgStructureEmployeeListView extends StandardListView<OrgStructureEmployee> {
}