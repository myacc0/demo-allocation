package uz.kapitalbank.allocation.view.allocobject;

import com.vaadin.flow.router.Route;
import io.jmix.core.DataManager;
import io.jmix.core.EntityStates;
import io.jmix.flowui.component.combobox.EntityComboBox;
import io.jmix.flowui.component.datepicker.TypedDatePicker;
import io.jmix.flowui.component.textfield.TypedTextField;
import io.jmix.flowui.view.EditedEntityContainer;
import io.jmix.flowui.view.MessageBundle;
import io.jmix.flowui.view.StandardDetailView;
import io.jmix.flowui.view.Subscribe;
import io.jmix.flowui.view.ViewComponent;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import uz.kapitalbank.allocation.entity.AllocObject;
import uz.kapitalbank.allocation.entity.FillMode;
import uz.kapitalbank.allocation.entity.ObjectGroup;
import uz.kapitalbank.allocation.view.FormChecks;
import uz.kapitalbank.allocation.view.main.MainView;

import java.time.LocalDate;

@Route(value = "alloc/objects/:id", layout = MainView.class)
@ViewController(id = "AllocObject.detail")
@ViewDescriptor(path = "allocObject-detail-view.xml")
@EditedEntityContainer("allocObjectDc")
public class AllocObjectDetailView extends StandardDetailView<AllocObject> {

    @ViewComponent
    private MessageBundle messageBundle;
    @ViewComponent
    private EntityComboBox<ObjectGroup> objectGroupField;
    @ViewComponent
    private TypedTextField<String> objectCodeField;
    @ViewComponent
    private TypedTextField<String> objectNameField;
    @ViewComponent
    private TypedDatePicker<LocalDate> startDateField;
    @ViewComponent
    private TypedDatePicker<LocalDate> endDateField;

    @Autowired
    private DataManager dataManager;
    @Autowired
    private EntityStates entityStates;

    private boolean loadedFromDwh;

    @Subscribe
    public void onReady(final ReadyEvent event) {
        loadedFromDwh = !entityStates.isNew(getEditedEntity())
                && fillModeOf(getEditedEntity().getObjectGroup()) == FillMode.AUTO;
        objectGroupField.setReadOnly(loadedFromDwh);
        objectCodeField.setReadOnly(loadedFromDwh);
        objectNameField.setReadOnly(loadedFromDwh);
        startDateField.setReadOnly(loadedFromDwh);
        endDateField.setReadOnly(loadedFromDwh);
    }

    @Subscribe
    public void onValidation(final ValidationEvent event) {
        AllocObject object = getEditedEntity();
        if (!loadedFromDwh && object.getObjectGroup() != null
                && fillModeOf(object.getObjectGroup()) != FillMode.MANUAL) {
            event.getErrors().add(messageBundle.getMessage("manualGroupRequired"));
        }
        if (FormChecks.endsBeforeStart(object.getStartDate(), object.getEndDate())) {
            event.getErrors().add(messageBundle.getMessage("endBeforeStart"));
        }
    }

    @Nullable
    private FillMode fillModeOf(@Nullable ObjectGroup group) {
        return group == null ? null : dataManager.load(ObjectGroup.class).id(group.getId()).one().getFillMode();
    }
}
