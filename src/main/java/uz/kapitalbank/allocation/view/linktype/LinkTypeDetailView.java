package uz.kapitalbank.allocation.view.linktype;

import com.vaadin.flow.router.Route;
import io.jmix.flowui.view.EditedEntityContainer;
import io.jmix.flowui.view.StandardDetailView;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import uz.kapitalbank.allocation.entity.LinkType;
import uz.kapitalbank.allocation.view.main.MainView;

@Route(value = "alloc/link-types/:id", layout = MainView.class)
@ViewController(id = "LinkType.detail")
@ViewDescriptor(path = "linkType-detail-view.xml")
@EditedEntityContainer("linkTypeDc")
public class LinkTypeDetailView extends StandardDetailView<LinkType> {
}
