package uz.kapitalbank.allocation.view.catalog;

import com.vaadin.flow.router.Route;
import io.jmix.flowui.view.*;
import uz.kapitalbank.allocation.entity.orgstructure.OrgStructurePosition;
import uz.kapitalbank.allocation.view.main.MainView;


@Route(value = "org-structure-positions", layout = MainView.class)
@ViewController(id = "alloc_OrgStructurePosition.list")
@ViewDescriptor(path = "org-structure-position-list-view.xml")
@LookupComponent("orgStructurePositionsDataGrid")
@DialogMode(width = "64em")
public class OrgStructurePositionListView extends StandardListView<OrgStructurePosition> {
}