package uz.kapitalbank.allocation.view.objectlink;

import com.vaadin.flow.data.renderer.Renderer;
import com.vaadin.flow.data.renderer.TextRenderer;
import com.vaadin.flow.router.Route;
import io.jmix.core.TimeSource;
import io.jmix.core.security.CurrentAuthentication;
import io.jmix.flowui.component.checkbox.JmixCheckbox;
import io.jmix.flowui.model.CollectionContainer;
import io.jmix.flowui.model.CollectionLoader;
import io.jmix.flowui.view.DialogMode;
import io.jmix.flowui.view.LookupComponent;
import io.jmix.flowui.view.MessageBundle;
import io.jmix.flowui.view.StandardListView;
import io.jmix.flowui.view.Subscribe;
import io.jmix.flowui.view.Supply;
import io.jmix.flowui.view.Target;
import io.jmix.flowui.view.ViewComponent;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import org.springframework.beans.factory.annotation.Autowired;
import uz.kapitalbank.allocation.entity.ObjectLink;
import uz.kapitalbank.allocation.service.DonorControl;
import uz.kapitalbank.allocation.service.DonorControlService;
import uz.kapitalbank.allocation.view.FormChecks;
import uz.kapitalbank.allocation.view.main.MainView;

import java.util.Map;
import java.util.UUID;

@Route(value = "alloc/object-links", layout = MainView.class)
@ViewController(id = "ObjectLink.list")
@ViewDescriptor(path = "objectLink-list-view.xml")
@LookupComponent("objectLinksDataGrid")
@DialogMode(width = "64em")
public class ObjectLinkListView extends StandardListView<ObjectLink> {

    @ViewComponent
    private MessageBundle messageBundle;

    @Autowired
    private DonorControlService donorControlService;
    @Autowired
    private TimeSource timeSource;

    @ViewComponent
    private CollectionLoader<ObjectLink> objectLinksDl;
    @ViewComponent
    private JmixCheckbox mineOnlyField;
    @Autowired
    private CurrentAuthentication currentAuthentication;

    private Map<UUID, DonorControl> donorControls = Map.of();

    @Subscribe
    public void onInit(final InitEvent event) {
        mineOnlyField.addValueChangeListener(change -> {
            if (change.getValue()) {
                objectLinksDl.setParameter("createdBy", currentAuthentication.getUser().getUsername());
            } else {
                objectLinksDl.removeParameter("createdBy");
            }
            objectLinksDl.load();
        });
    }

    @Subscribe(id = "objectLinksDc", target = Target.DATA_CONTAINER)
    public void onObjectLinksDcCollectionChange(final CollectionContainer.CollectionChangeEvent<ObjectLink> event) {
        donorControls = donorControlService.byLink(timeSource.now().toLocalDate());
    }

    @Supply(to = "objectLinksDataGrid.donorControl", subject = "renderer")
    private Renderer<ObjectLink> donorControlRenderer() {
        return new TextRenderer<>(link -> {
            DonorControl control = donorControls.get(link.getId());
            if (control == null) {
                return "";
            }
            return switch (control.status()) {
                case OK -> messageBundle.getMessage("controlOk");
                case UNDER -> messageBundle.formatMessage("controlUnder",
                        FormChecks.percent(control.totalPct()), FormChecks.percent(control.deviationPct()));
                case OVER -> messageBundle.formatMessage("controlOver", FormChecks.percent(control.totalPct()));
            };
        });
    }
}
