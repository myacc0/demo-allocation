package uz.kapitalbank.allocation.view.objectgroup;

import com.vaadin.flow.data.renderer.Renderer;
import com.vaadin.flow.data.renderer.TextRenderer;
import com.vaadin.flow.router.Route;
import uz.kapitalbank.allocation.view.StatusBadges;
import io.jmix.core.Messages;
import io.jmix.core.security.CurrentAuthentication;
import uz.kapitalbank.allocation.entity.CalcRun;
import uz.kapitalbank.allocation.entity.TriggerType;
import uz.kapitalbank.allocation.run.CalcRunQueue;
import io.jmix.flowui.model.CollectionContainer;
import io.jmix.flowui.view.Supply;
import io.jmix.flowui.view.Target;
import uz.kapitalbank.allocation.service.ObjectGroupHierarchy;
import java.util.Map;
import java.util.UUID;
import io.jmix.core.security.EntityOp;
import io.jmix.flowui.Notifications;
import io.jmix.flowui.action.list.ItemTrackingAction;
import io.jmix.flowui.component.grid.TreeDataGrid;
import io.jmix.flowui.kit.action.ActionPerformedEvent;
import io.jmix.flowui.model.CollectionLoader;
import io.jmix.flowui.view.DialogMode;
import io.jmix.flowui.view.LookupComponent;
import io.jmix.flowui.view.MessageBundle;
import io.jmix.flowui.view.StandardListView;
import io.jmix.flowui.component.checkbox.JmixCheckbox;
import io.jmix.flowui.view.Subscribe;
import io.jmix.flowui.view.ViewComponent;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import org.springframework.beans.factory.annotation.Autowired;
import uz.kapitalbank.allocation.entity.FillMode;
import uz.kapitalbank.allocation.entity.ObjectGroup;
import uz.kapitalbank.allocation.view.main.MainView;

@Route(value = "alloc/object-groups", layout = MainView.class)
@ViewController(id = "ObjectGroup.list")
@ViewDescriptor(path = "objectGroup-list-view.xml")
@LookupComponent("objectGroupsDataGrid")
@DialogMode(width = "64em")
public class ObjectGroupListView extends StandardListView<ObjectGroup> {

    @ViewComponent
    private TreeDataGrid<ObjectGroup> objectGroupsDataGrid;
    @ViewComponent
    private CollectionLoader<ObjectGroup> objectGroupsDl;
    @ViewComponent
    private MessageBundle messageBundle;

    @Autowired
    private CalcRunQueue calcRunQueue;
    @Autowired
    private CurrentAuthentication currentAuthentication;
    @Autowired
    private Notifications notifications;

    @ViewComponent("objectGroupsDataGrid.loadObjectsAction")
    private ItemTrackingAction<ObjectGroup> loadObjectsAction;

    @Autowired
    private ObjectGroupHierarchy objectGroupHierarchy;

    @ViewComponent
    private JmixCheckbox mineOnlyField;

    private Map<UUID, Long> objectCounts = Map.of();

    @Subscribe
    public void onInit(final InitEvent event) {
        loadObjectsAction.setConstraintEntityOp(EntityOp.UPDATE);
        mineOnlyField.addValueChangeListener(change -> {
            if (change.getValue()) {
                objectGroupsDl.setParameter("createdBy", currentAuthentication.getUser().getUsername());
            } else {
                objectGroupsDl.removeParameter("createdBy");
            }
            objectGroupsDl.load();
        });
    }

    @Subscribe(id = "objectGroupsDc", target = Target.DATA_CONTAINER)
    public void onObjectGroupsDcCollectionChange(final CollectionContainer.CollectionChangeEvent<ObjectGroup> event) {
        objectCounts = objectGroupHierarchy.objectCounts();
    }

    @Supply(to = "objectGroupsDataGrid.objectCount", subject = "renderer")
    private Renderer<ObjectGroup> objectCountRenderer() {
        return new TextRenderer<>(group -> {
            Long count = objectCounts.get(group.getId());
            return count == null ? "" : count.toString();
        });
    }

    @Subscribe("objectGroupsDataGrid.loadObjectsAction")
    public void onLoadObjectsAction(final ActionPerformedEvent event) {
        ObjectGroup group = objectGroupsDataGrid.getSingleSelectedItem();
        if (group == null || group.getFillMode() != FillMode.AUTO) {
            notifications.show(messageBundle.getMessage("autoGroupRequired"));
            return;
        }
        CalcRun run = calcRunQueue.enqueueObjectLoad(group, TriggerType.MANUAL,
                currentAuthentication.getUser().getUsername());
        notifications.create(messageBundle.formatMessage("loadQueued", run.getSysCode()))
                .withType(Notifications.Type.SUCCESS)
                .show();
        objectGroupsDl.load();
    }

    @Autowired
    private Messages messages;

    @Supply(to = "objectGroupsDataGrid.fillMode", subject = "renderer")
    private Renderer<ObjectGroup> fillModeRenderer() {
        return StatusBadges.renderer(messages, ObjectGroup::getFillMode);
    }
}
