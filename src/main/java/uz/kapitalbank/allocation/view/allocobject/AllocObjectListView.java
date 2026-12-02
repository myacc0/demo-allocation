package uz.kapitalbank.allocation.view.allocobject;

import com.vaadin.flow.router.Route;
import io.jmix.core.TimeSource;
import io.jmix.core.security.CurrentAuthentication;
import io.jmix.flowui.component.checkbox.JmixCheckbox;
import io.jmix.flowui.component.combobox.EntityComboBox;
import io.jmix.flowui.model.CollectionLoader;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import uz.kapitalbank.allocation.entity.ObjectGroup;
import uz.kapitalbank.allocation.service.ObjectGroupHierarchy;
import io.jmix.flowui.action.list.RemoveAction;
import io.jmix.flowui.component.grid.DataGrid;
import io.jmix.flowui.view.DialogMode;
import io.jmix.flowui.view.LookupComponent;
import io.jmix.flowui.view.StandardListView;
import io.jmix.flowui.view.Subscribe;
import io.jmix.flowui.view.ViewComponent;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import uz.kapitalbank.allocation.entity.AllocObject;
import uz.kapitalbank.allocation.entity.FillMode;
import uz.kapitalbank.allocation.view.main.MainView;

@Route(value = "alloc/objects", layout = MainView.class)
@ViewController(id = "AllocObject.list")
@ViewDescriptor(path = "allocObject-list-view.xml")
@LookupComponent("allocObjectsDataGrid")
@DialogMode(width = "64em")
public class AllocObjectListView extends StandardListView<AllocObject> {

    @ViewComponent
    private DataGrid<AllocObject> allocObjectsDataGrid;
    @ViewComponent("allocObjectsDataGrid.removeAction")
    private RemoveAction<AllocObject> removeAction;

    @ViewComponent
    private CollectionLoader<AllocObject> allocObjectsDl;
    @ViewComponent
    private EntityComboBox<ObjectGroup> groupFilterField;
    @ViewComponent
    private JmixCheckbox activeOnlyField;
    @ViewComponent
    private JmixCheckbox mineOnlyField;

    @Autowired
    private ObjectGroupHierarchy objectGroupHierarchy;
    @Autowired
    private CurrentAuthentication currentAuthentication;
    @Autowired
    private TimeSource timeSource;

    @Subscribe
    public void onInit(final InitEvent event) {
        removeAction.addEnabledRule(() -> allocObjectsDataGrid.getSelectedItems().stream()
                .noneMatch(object -> object.getObjectGroup().getFillMode() == FillMode.AUTO));
        activeOnlyField.setValue(true);
        applyQuickFilters();
        groupFilterField.addValueChangeListener(change -> reload());
        activeOnlyField.addValueChangeListener(change -> reload());
        mineOnlyField.addValueChangeListener(change -> reload());
    }

    private void reload() {
        applyQuickFilters();
        allocObjectsDl.load();
    }

    private void applyQuickFilters() {
        setOrRemove("groupIds", groupFilterField.getValue() == null ? null
                : objectGroupHierarchy.withDescendants(groupFilterField.getValue().getId()));
        setOrRemove("activeOn", activeOnlyField.getValue() ? timeSource.now().toLocalDate() : null);
        setOrRemove("createdBy", mineOnlyField.getValue() ? currentAuthentication.getUser().getUsername() : null);
    }

    private void setOrRemove(String parameter, @Nullable Object value) {
        if (value == null) {
            allocObjectsDl.removeParameter(parameter);
        } else {
            allocObjectsDl.setParameter(parameter, value);
        }
    }
}
