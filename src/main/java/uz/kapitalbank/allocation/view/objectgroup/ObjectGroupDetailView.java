package uz.kapitalbank.allocation.view.objectgroup;

import com.vaadin.flow.component.AbstractField;
import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import io.jmix.flowui.component.codeeditor.CodeEditor;
import io.jmix.flowui.component.textfield.TypedTextField;
import io.jmix.flowui.model.InstanceContainer;
import io.jmix.flowui.view.Target;
import java.util.LinkedHashMap;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.router.Route;
import io.jmix.core.DataManager;
import io.jmix.core.EntityStates;
import io.jmix.flowui.Dialogs;
import io.jmix.flowui.Notifications;
import io.jmix.flowui.component.combobox.JmixComboBox;
import io.jmix.flowui.component.valuepicker.JmixValuePicker;
import io.jmix.flowui.kit.action.ActionPerformedEvent;
import io.jmix.flowui.view.EditedEntityContainer;
import io.jmix.flowui.view.MessageBundle;
import io.jmix.flowui.view.StandardDetailView;
import io.jmix.flowui.view.Subscribe;
import io.jmix.flowui.view.ViewComponent;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import uz.kapitalbank.allocation.run.CalcRunQueue;
import uz.kapitalbank.allocation.run.TestOutcome;
import uz.kapitalbank.allocation.security.EntityPermissions;
import uz.kapitalbank.allocation.service.ObjectLoadResult;
import io.jmix.core.security.CurrentAuthentication;
import org.quartz.CronExpression;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import uz.kapitalbank.allocation.entity.FillMode;
import uz.kapitalbank.allocation.entity.ObjectGroup;
import uz.kapitalbank.allocation.entity.SubjectType;
import uz.kapitalbank.allocation.integration.CodeName;
import uz.kapitalbank.allocation.integration.OrgStructureProvider;
import uz.kapitalbank.allocation.integration.SqlQueryException;
import uz.kapitalbank.allocation.integration.UmidaDictionaries;
import uz.kapitalbank.allocation.service.ObjectGroupLoader;
import uz.kapitalbank.allocation.view.FormChecks;
import uz.kapitalbank.allocation.view.SubdivisionLookup;
import uz.kapitalbank.allocation.view.main.MainView;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Route(value = "alloc/object-groups/:id", layout = MainView.class)
@ViewController(id = "ObjectGroup.detail")
@ViewDescriptor(path = "objectGroup-detail-view.xml")
@EditedEntityContainer("objectGroupDc")
public class ObjectGroupDetailView extends StandardDetailView<ObjectGroup> {

    @ViewComponent
    private MessageBundle messageBundle;
    @ViewComponent
    private JmixComboBox<String> domainCodeField;
    @ViewComponent
    private JmixComboBox<String> dataProductCodeField;
    @ViewComponent
    private JmixValuePicker<String> ownerDeptCodeField;
    @ViewComponent
    private JmixComboBox<String> schedulePresetField;
    @ViewComponent
    private TypedTextField<String> scheduleCronField;
    @ViewComponent
    private CodeEditor loadSqlField;
    @ViewComponent
    private HorizontalLayout loadSqlActions;

    @Autowired
    private UmidaDictionaries umidaDictionaries;
    @Autowired
    private OrgStructureProvider orgStructureProvider;
    @Autowired
    private SubdivisionLookup subdivisionLookup;
    @Autowired
    private ObjectGroupLoader objectGroupLoader;
    @Autowired
    private DataManager dataManager;
    @Autowired
    private EntityStates entityStates;
    @Autowired
    private Dialogs dialogs;
    @Autowired
    private Notifications notifications;

    @Autowired
    private CalcRunQueue calcRunQueue;
    @Autowired
    private CurrentAuthentication currentAuthentication;

    private static final Map<String, String> SCHEDULE_PRESETS = schedulePresets();

    @ViewComponent
    private Button checkQueryButton;
    @Autowired
    private EntityPermissions entityPermissions;

    private FillMode loadedFillMode;
    private Map<String, String> departmentNames = Map.of();

    @Subscribe
    public void onInit(final InitEvent event) {
        bindCodeNames(domainCodeField, umidaDictionaries.domains());
        bindCodeNames(dataProductCodeField, umidaDictionaries.dataProducts());
        departmentNames = orgStructureProvider.subjects(SubjectType.DEPARTMENT).stream()
                .collect(Collectors.toMap(CodeName::code, CodeName::name));
        ownerDeptCodeField.setFormatter(code -> code == null ? null : departmentNames.getOrDefault(code, code));
    }

    @Subscribe("ownerDeptCodeField.lookup")
    public void onOwnerDeptCodeFieldLookup(final ActionPerformedEvent event) {
        if (ownerDeptCodeField.isReadOnly()) {
            return;
        }
        subdivisionLookup.open(this, departmentNames.keySet(), getEditedEntity()::setOwnerDeptCode);
    }

    @Subscribe
    public void onReady(final ReadyEvent event) {
        loadedFillMode = entityStates.isNew(getEditedEntity()) ? null : getEditedEntity().getFillMode();
        schedulePresetField.setItems(SCHEDULE_PRESETS.keySet());
        schedulePresetField.setItemLabelGenerator(cron -> messageBundle.getMessage(SCHEDULE_PRESETS.get(cron)));
        checkQueryButton.setEnabled(entityPermissions.canUpdate(ObjectGroup.class));
        refreshAutoFields();
    }

    @Subscribe("schedulePresetField")
    public void onSchedulePresetChange(
            final AbstractField.ComponentValueChangeEvent<JmixComboBox<String>, String> event) {
        if (event.isFromClient() && event.getValue() != null) {
            getEditedEntity().setScheduleCron(event.getValue());
        }
    }

    @Subscribe(id = "objectGroupDc", target = Target.DATA_CONTAINER)
    public void onObjectGroupDcItemPropertyChange(final InstanceContainer.ItemPropertyChangeEvent<ObjectGroup> event) {
        if ("fillMode".equals(event.getProperty())) {
            refreshAutoFields();
        }
    }

    private void refreshAutoFields() {
        boolean auto = getEditedEntity().getFillMode() == FillMode.AUTO;
        schedulePresetField.setVisible(auto);
        scheduleCronField.setVisible(auto);
        loadSqlField.setVisible(auto);
        loadSqlActions.setVisible(auto);
    }

    @Subscribe(id = "checkQueryButton", subject = "clickListener")
    public void onCheckQueryButtonClick(final ClickEvent<Button> event) {
        ObjectGroup group = getEditedEntity();
        if (!entityPermissions.canUpdate(ObjectGroup.class)) {
            return;
        }
        if (group.getFillMode() != FillMode.AUTO || !StringUtils.hasText(group.getLoadSql())) {
            notifications.show(messageBundle.getMessage("autoSqlRequired"));
            return;
        }
        try {
            ObjectLoadResult result = objectGroupLoader.preview(group, group.getLoadSql());
            recordTest(TestOutcome.success(result.rowsTotal(), result.errors(), result.executedSql()));
            ObjectLoadResultDialog.show(dialogs, messageBundle, messageBundle.getMessage("checkQuery"), result);
        } catch (SqlQueryException e) {
            recordTest(TestOutcome.failure(group.getLoadSql(), e.getMessage()));
            notifications.create(e.getMessage()).withType(Notifications.Type.ERROR).show();
        }
    }

    private void recordTest(TestOutcome outcome) {
        if (!entityStates.isNew(getEditedEntity())) {
            calcRunQueue.recordObjectLoadTest(getEditedEntity(), currentAuthentication.getUser().getUsername(), outcome);
        }
    }

    @Subscribe
    public void onValidation(final ValidationEvent event) {
        ObjectGroup group = getEditedEntity();
        if (group.getFillMode() == FillMode.AUTO && !StringUtils.hasText(group.getLoadSql())) {
            event.getErrors().add(messageBundle.getMessage("autoSqlRequired"));
        }
        if (group.getFillMode() == FillMode.AUTO && !StringUtils.hasText(group.getScheduleCron())) {
            event.getErrors().add(messageBundle.getMessage("autoScheduleRequired"));
        }
        if (StringUtils.hasText(group.getScheduleCron()) && !CronExpression.isValidExpression(group.getScheduleCron())) {
            event.getErrors().add(messageBundle.getMessage("scheduleInvalid"));
        }
        if (FormChecks.endsBeforeStart(group.getStartDate(), group.getEndDate())) {
            event.getErrors().add(messageBundle.getMessage("endBeforeStart"));
        }
        if (isOwnAncestor(group)) {
            event.getErrors().add(messageBundle.getMessage("parentCycle"));
        }
        boolean hasObjects = !entityStates.isNew(group) && countObjects(group) > 0;
        if (hasObjects && group.getFillMode() == FillMode.FOLDER) {
            event.getErrors().add(messageBundle.getMessage("folderWithObjects"));
        }
        if (hasObjects && loadedFillMode != null && loadedFillMode != group.getFillMode()) {
            event.getErrors().add(messageBundle.getMessage("fillModeLocked"));
        }
    }

    private boolean isOwnAncestor(ObjectGroup group) {
        ObjectGroup current = group.getParent();
        int depth = 0;
        while (current != null && depth++ < 100) {
            if (current.equals(group)) {
                return true;
            }
            current = dataManager.load(ObjectGroup.class).id(current.getId()).one().getParent();
        }
        return false;
    }

    private long countObjects(ObjectGroup group) {
        return dataManager.loadValue("select count(e) from AllocObject e where e.objectGroup = :group", Long.class)
                .parameter("group", group)
                .one();
    }

    private static Map<String, String> schedulePresets() {
        Map<String, String> presets = new LinkedHashMap<>();
        presets.put("0 0 6 * * ?", "scheduleDaily");
        presets.put("0 0 6 ? * MON", "scheduleWeekly");
        presets.put("0 0 7 1 * ?", "scheduleMonthly");
        return presets;
    }

    private static void bindCodeNames(JmixComboBox<String> field, List<CodeName> items) {
        Map<String, String> names = items.stream().collect(Collectors.toMap(CodeName::code, CodeName::name));
        field.setItems(items.stream().map(CodeName::code).toList());
        field.setItemLabelGenerator(code -> names.getOrDefault(code, code));
    }

}
