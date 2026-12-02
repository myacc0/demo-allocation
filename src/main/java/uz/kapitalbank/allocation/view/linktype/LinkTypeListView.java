package uz.kapitalbank.allocation.view.linktype;

import com.vaadin.flow.router.Route;
import io.jmix.flowui.view.DialogMode;
import io.jmix.flowui.view.LookupComponent;
import io.jmix.flowui.view.StandardListView;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import uz.kapitalbank.allocation.entity.LinkType;
import uz.kapitalbank.allocation.view.main.MainView;

@Route(value = "alloc/link-types", layout = MainView.class)
@ViewController(id = "LinkType.list")
@ViewDescriptor(path = "linkType-list-view.xml")
@LookupComponent("linkTypesDataGrid")
@DialogMode(width = "64em")
public class LinkTypeListView extends StandardListView<LinkType> {
}
