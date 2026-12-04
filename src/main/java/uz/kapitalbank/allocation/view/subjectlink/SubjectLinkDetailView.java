package uz.kapitalbank.allocation.view.subjectlink;

import com.vaadin.flow.component.AbstractField;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.combobox.dataview.ComboBoxListDataView;
import com.vaadin.flow.router.Route;
import org.jspecify.annotations.Nullable;
import io.jmix.flowui.component.combobox.EntityComboBox;
import io.jmix.flowui.component.radiobuttongroup.JmixRadioButtonGroup;
import io.jmix.flowui.component.textfield.JmixBigDecimalField;
import uz.kapitalbank.allocation.entity.AllocObject;
import uz.kapitalbank.allocation.entity.LinkLevel;
import uz.kapitalbank.allocation.entity.Metric;
import uz.kapitalbank.allocation.entity.ObjectGroup;
import io.jmix.core.DataManager;
import io.jmix.core.Id;
import io.jmix.core.TimeSource;
import io.jmix.flowui.component.combobox.JmixComboBox;
import io.jmix.flowui.component.valuepicker.JmixValuePicker;
import io.jmix.flowui.kit.action.ActionPerformedEvent;
import io.jmix.flowui.model.InstanceContainer;
import io.jmix.flowui.view.EditedEntityContainer;
import io.jmix.flowui.view.MessageBundle;
import io.jmix.flowui.view.StandardDetailView;
import io.jmix.flowui.view.Subscribe;
import io.jmix.flowui.view.Target;
import io.jmix.flowui.view.ViewComponent;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import org.springframework.beans.factory.annotation.Autowired;
import uz.kapitalbank.allocation.entity.SubjectLink;
import uz.kapitalbank.allocation.entity.SubjectRole;
import uz.kapitalbank.allocation.entity.SubjectType;
import uz.kapitalbank.allocation.entity.WeightMode;
import uz.kapitalbank.allocation.integration.CodeName;
import uz.kapitalbank.allocation.integration.OrgStructureProvider;
import uz.kapitalbank.allocation.service.DonorControl;
import uz.kapitalbank.allocation.service.DonorControlService;
import uz.kapitalbank.allocation.view.FormChecks;
import uz.kapitalbank.allocation.view.SubdivisionLookup;
import uz.kapitalbank.allocation.view.main.MainView;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Route(value = "alloc/subject-links/:id", layout = MainView.class)
@ViewController(id = "SubjectLink.detail")
@ViewDescriptor(path = "subjectLink-detail-view.xml")
@EditedEntityContainer("subjectLinkDc")
public class SubjectLinkDetailView extends StandardDetailView<SubjectLink> {

    /** The length of the column {@code SUBJECT_NAME}. */
    private static final int SUBJECT_NAME_LENGTH = 256;

    @ViewComponent
    private MessageBundle messageBundle;
    @ViewComponent
    private JmixComboBox<String> subjectCodeField;
    @ViewComponent
    private JmixValuePicker<String> subjectDepartmentField;
    @ViewComponent
    private JmixRadioButtonGroup<LinkLevel> toLevelField;
    @ViewComponent
    private EntityComboBox<AllocObject> toObjectField;
    @ViewComponent
    private EntityComboBox<ObjectGroup> toGroupField;
    @ViewComponent
    private JmixBigDecimalField weightPctField;
    @ViewComponent
    private EntityComboBox<Metric> weightMetricField;

    @ViewComponent
    private Span donorControlHint;

    @Autowired
    private DataManager dataManager;
    @Autowired
    private DonorControlService donorControlService;
    @Autowired
    private TimeSource timeSource;
    @Autowired
    private OrgStructureProvider orgStructureProvider;
    @Autowired
    private SubdivisionLookup subdivisionLookup;

    private List<CodeName> subjects = List.of();
    private ComboBoxListDataView<String> subjectsView;

    @Subscribe
    public void onInit(final InitEvent event) {
        toLevelField.setItems(LinkLevel.class);
        Map<String, String> names = new HashMap<>();
        for (SubjectType type : SubjectType.values()) {
            orgStructureProvider.subjects(type).forEach(subject -> names.put(subject.code(), subject.name()));
        }
        subjectsView = subjectCodeField.setItems(List.copyOf(names.keySet()));
        subjectsView.setSortComparator((left, right) -> names.get(left).compareTo(names.get(right)));
        subjectCodeField.setItemLabelGenerator(code -> names.getOrDefault(code, code));
        subjectDepartmentField.setFormatter(code -> code == null ? null : names.getOrDefault(code, code));
    }

    @Subscribe("subjectDepartmentField.lookup")
    public void onSubjectDepartmentFieldLookup(final ActionPerformedEvent event) {
        if (subjectDepartmentField.isReadOnly()) {
            return;
        }
        Set<String> codes = subjects.stream().map(CodeName::code).collect(Collectors.toSet());
        subdivisionLookup.open(this, codes, getEditedEntity()::setSubjectCode);
    }

    @Subscribe
    public void onReady(final ReadyEvent event) {
        refreshSubjects(getEditedEntity().getSubjectType());
        toLevelField.setValue(getEditedEntity().getToGroup() != null ? LinkLevel.GROUP : LinkLevel.OBJECT);
        refreshFieldVisibility();
        refreshDonorControlHint();
    }

    @Subscribe("toLevelField")
    public void onToLevelChange(
            final AbstractField.ComponentValueChangeEvent<JmixRadioButtonGroup<LinkLevel>, LinkLevel> event) {
        if (event.isFromClient()) {
            getEditedEntity().setToObject(null);
            getEditedEntity().setToGroup(null);
        }
        refreshFieldVisibility();
    }

    private void refreshFieldVisibility() {
        boolean toGroup = toLevelField.getValue() == LinkLevel.GROUP;
        toObjectField.setVisible(!toGroup);
        toGroupField.setVisible(toGroup);
        weightPctField.setVisible(getEditedEntity().getWeightMode() == WeightMode.FIXED_PCT);
        weightMetricField.setVisible(getEditedEntity().getWeightMode() == WeightMode.METRIC);
    }

    @Subscribe
    public void onValidation(final ValidationEvent event) {
        SubjectLink link = getEditedEntity();
        if ((link.getToObject() == null) == (link.getToGroup() == null)) {
            event.getErrors().add(messageBundle.getMessage("receiverExactlyOne"));
        }
        if (link.getWeightMode() == WeightMode.FIXED_PCT && FormChecks.notPercent(link.getWeightPct())) {
            event.getErrors().add(messageBundle.getMessage("weightPctRequired"));
        }
        if (link.getWeightMode() == WeightMode.METRIC && link.getWeightMetric() == null) {
            event.getErrors().add(messageBundle.getMessage("weightMetricRequired"));
        }
        if (link.getRole() != null && link.getWeightMode() != WeightMode.NONE && isNonAllocating(link.getRole())) {
            event.getErrors().add(messageBundle.getMessage("nonAllocatingRole"));
        }
        if (FormChecks.endsBeforeStart(link.getStartDate(), link.getEndDate())) {
            event.getErrors().add(messageBundle.getMessage("endBeforeStart"));
        }
        if (link.getSubjectCode() != null) {
            DonorControl control = donorControlService.forSubjectLink(link, controlDate(link));
            if (control.status() == DonorControl.Status.OVER) {
                event.getErrors().add(
                        messageBundle.formatMessage("donorOver", FormChecks.percent(control.totalPct())));
            }
        }
    }

    private void refreshDonorControlHint() {
        SubjectLink link = getEditedEntity();
        if (link.getSubjectCode() == null) {
            donorControlHint.setText("");
            return;
        }
        DonorControl control = donorControlService.forSubjectLink(link, controlDate(link));
        donorControlHint.setText(switch (control.status()) {
            case OK -> messageBundle.getMessage("donorOk");
            case UNDER -> messageBundle.formatMessage("donorUnder",
                    FormChecks.percent(control.totalPct()), FormChecks.percent(control.deviationPct()));
            case OVER -> messageBundle.formatMessage("donorOver", FormChecks.percent(control.totalPct()));
        });
    }

    private LocalDate controlDate(SubjectLink link) {
        LocalDate today = timeSource.now().toLocalDate();
        return link.getStartDate() != null && link.getStartDate().isAfter(today) ? link.getStartDate() : today;
    }

    @Subscribe
    public void onBeforeSave(final BeforeSaveEvent event) {
        if (getEditedEntity().getWeightMode() != WeightMode.FIXED_PCT) {
            getEditedEntity().setWeightPct(null);
        }
        if (getEditedEntity().getWeightMode() != WeightMode.METRIC) {
            getEditedEntity().setWeightMetric(null);
        }
    }

    @Subscribe(id = "subjectLinkDc", target = Target.DATA_CONTAINER)
    public void onSubjectLinkDcItemPropertyChange(final InstanceContainer.ItemPropertyChangeEvent<SubjectLink> event) {
        SubjectLink link = event.getItem();
        switch (event.getProperty()) {
            case "subjectType" -> {
                link.setSubjectCode(null);
                link.setSubjectName(null);
                refreshSubjects(link.getSubjectType());
            }
            case "subjectCode" -> link.setSubjectName(subjects.stream()
                    .filter(subject -> subject.code().equals(link.getSubjectCode()))
                    .map(CodeName::name)
                    .map(SubjectLinkDetailView::fitSubjectName)
                    .findFirst()
                    .orElse(null));
            case "role" -> {
                if (link.getRole() != null && isNonAllocating(link.getRole())) {
                    link.setWeightMode(WeightMode.NONE);
                }
            }
            case "weightMode" -> refreshFieldVisibility();
            default -> {
            }
        }
        refreshDonorControlHint();
    }

    private void refreshSubjects(@Nullable SubjectType type) {
        subjects = type == null ? List.of() : orgStructureProvider.subjects(type);
        Set<String> codes = subjects.stream().map(CodeName::code).collect(Collectors.toSet());
        subjectsView.setFilter(codes::contains);
        boolean department = type == SubjectType.DEPARTMENT;
        subjectDepartmentField.setVisible(department);
        subjectCodeField.setVisible(!department);
    }

    /** The name with its brackets (position, department) can be longer than the column {@code SUBJECT_NAME}. */
    private static String fitSubjectName(String name) {
        return name.length() <= SUBJECT_NAME_LENGTH ? name : name.substring(0, SUBJECT_NAME_LENGTH - 1) + "…";
    }

    private boolean isNonAllocating(SubjectRole role) {
        SubjectRole loaded = dataManager.load(Id.of(role)).one();
        return !Boolean.TRUE.equals(loaded.getAllocation());
    }
}
