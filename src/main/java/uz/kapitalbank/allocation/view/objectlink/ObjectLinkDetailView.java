package uz.kapitalbank.allocation.view.objectlink;

import com.vaadin.flow.component.AbstractField;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.Route;
import io.jmix.core.TimeSource;
import io.jmix.flowui.component.combobox.EntityComboBox;
import io.jmix.flowui.component.radiobuttongroup.JmixRadioButtonGroup;
import io.jmix.flowui.component.textfield.JmixBigDecimalField;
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
import uz.kapitalbank.allocation.entity.AllocObject;
import uz.kapitalbank.allocation.entity.LinkLevel;
import uz.kapitalbank.allocation.entity.Metric;
import uz.kapitalbank.allocation.entity.ObjectGroup;
import uz.kapitalbank.allocation.entity.ObjectLink;
import uz.kapitalbank.allocation.entity.WeightMode;
import uz.kapitalbank.allocation.service.DonorControl;
import uz.kapitalbank.allocation.service.DonorControlService;
import uz.kapitalbank.allocation.service.LinkOverlapChecker;
import uz.kapitalbank.allocation.service.ObjectGroupHierarchy;
import uz.kapitalbank.allocation.view.FormChecks;
import uz.kapitalbank.allocation.view.main.MainView;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Objects;

@Route(value = "alloc/object-links/:id", layout = MainView.class)
@ViewController(id = "ObjectLink.detail")
@ViewDescriptor(path = "objectLink-detail-view.xml")
@EditedEntityContainer("objectLinkDc")
public class ObjectLinkDetailView extends StandardDetailView<ObjectLink> {

    private static final String SUBJECT_LINK_TYPE_CODE = "SUBJECT_OBJECT";
    private static final BigDecimal FULL = BigDecimal.valueOf(100);

    @ViewComponent
    private MessageBundle messageBundle;
    @ViewComponent
    private JmixRadioButtonGroup<LinkLevel> fromLevelField;
    @ViewComponent
    private JmixRadioButtonGroup<LinkLevel> toLevelField;
    @ViewComponent
    private EntityComboBox<AllocObject> fromObjectField;
    @ViewComponent
    private EntityComboBox<ObjectGroup> fromGroupField;
    @ViewComponent
    private EntityComboBox<AllocObject> toObjectField;
    @ViewComponent
    private EntityComboBox<ObjectGroup> toGroupField;
    @ViewComponent
    private JmixBigDecimalField weightPctField;
    @ViewComponent
    private EntityComboBox<Metric> weightMetricField;
    @ViewComponent
    private Span shareHint;
    @ViewComponent
    private Span donorControlHint;

    @Autowired
    private DonorControlService donorControlService;
    @Autowired
    private LinkOverlapChecker linkOverlapChecker;
    @Autowired
    private ObjectGroupHierarchy objectGroupHierarchy;
    @Autowired
    private TimeSource timeSource;

    @Subscribe
    public void onInit(final InitEvent event) {
        fromLevelField.setItems(LinkLevel.class);
        toLevelField.setItems(LinkLevel.class);
    }

    @Subscribe
    public void onReady(final ReadyEvent event) {
        ObjectLink link = getEditedEntity();
        fromLevelField.setValue(link.getFromGroup() != null ? LinkLevel.GROUP : LinkLevel.OBJECT);
        toLevelField.setValue(link.getToGroup() != null ? LinkLevel.GROUP : LinkLevel.OBJECT);
        refreshFieldVisibility();
        refreshHints();
    }

    @Subscribe("fromLevelField")
    public void onFromLevelChange(
            final AbstractField.ComponentValueChangeEvent<JmixRadioButtonGroup<LinkLevel>, LinkLevel> event) {
        if (event.isFromClient()) {
            getEditedEntity().setFromObject(null);
            getEditedEntity().setFromGroup(null);
        }
        refreshFieldVisibility();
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

    @Subscribe(id = "objectLinkDc", target = Target.DATA_CONTAINER)
    public void onObjectLinkDcItemPropertyChange(final InstanceContainer.ItemPropertyChangeEvent<ObjectLink> event) {
        refreshFieldVisibility();
        refreshHints();
    }

    @Subscribe
    public void onValidation(final ValidationEvent event) {
        ObjectLink link = getEditedEntity();
        boolean donorSet = (link.getFromObject() == null) != (link.getFromGroup() == null);
        boolean receiverSet = (link.getToObject() == null) != (link.getToGroup() == null);
        if (!donorSet) {
            event.getErrors().add(messageBundle.getMessage("donorExactlyOne"));
        }
        if (!receiverSet) {
            event.getErrors().add(messageBundle.getMessage("receiverExactlyOne"));
        }
        boolean sameObject = link.getFromObject() != null && Objects.equals(link.getFromObject(), link.getToObject());
        boolean sameGroup = link.getFromGroup() != null && Objects.equals(link.getFromGroup(), link.getToGroup());
        if (sameObject || sameGroup) {
            event.getErrors().add(messageBundle.getMessage("donorEqualsReceiver"));
        }
        if (link.getWeightMode() == WeightMode.FIXED_PCT && FormChecks.notPercent(link.getWeightPct())) {
            event.getErrors().add(messageBundle.getMessage("weightPctRequired"));
        }
        if (link.getWeightMode() == WeightMode.METRIC && link.getWeightMetric() == null) {
            event.getErrors().add(messageBundle.getMessage("weightMetricRequired"));
        }
        if (link.getLinkType() != null && SUBJECT_LINK_TYPE_CODE.equals(link.getLinkType().getCode())) {
            event.getErrors().add(messageBundle.getMessage("subjectLinkType"));
        }
        if (FormChecks.endsBeforeStart(link.getStartDate(), link.getEndDate())) {
            event.getErrors().add(messageBundle.getMessage("endBeforeStart"));
        }
        if (donorSet && receiverSet && linkOverlapChecker.hasOverlappingDuplicate(link)) {
            event.getErrors().add(messageBundle.getMessage("overlappingDuplicate"));
        }
        if (donorSet) {
            DonorControl control = donorControlService.forLink(link, controlDate(link));
            if (control.status() == DonorControl.Status.OVER) {
                event.getErrors().add(messageBundle.formatMessage("donorOver", FormChecks.percent(control.totalPct())));
            }
        }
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

    private void refreshFieldVisibility() {
        boolean fromGroup = fromLevelField.getValue() == LinkLevel.GROUP;
        boolean toGroup = toLevelField.getValue() == LinkLevel.GROUP;
        fromObjectField.setVisible(!fromGroup);
        fromGroupField.setVisible(fromGroup);
        toObjectField.setVisible(!toGroup);
        toGroupField.setVisible(toGroup);
        weightPctField.setVisible(getEditedEntity().getWeightMode() == WeightMode.FIXED_PCT);
        weightMetricField.setVisible(getEditedEntity().getWeightMode() == WeightMode.METRIC);
    }

    private void refreshHints() {
        ObjectLink link = getEditedEntity();
        shareHint.setText(shareHintText(link));
        donorControlHint.setText(donorControlText(link));
    }

    private String shareHintText(ObjectLink link) {
        if (link.getToGroup() == null || link.getWeightMode() == WeightMode.NONE || link.getWeightMode() == null) {
            return "";
        }
        long objects = objectGroupHierarchy.countActiveObjects(link.getToGroup().getId(), controlDate(link));
        if (objects == 0) {
            return messageBundle.getMessage("shareHintEmpty");
        }
        BigDecimal linkPct = link.getWeightMode() == WeightMode.FIXED_PCT && link.getWeightPct() != null
                ? link.getWeightPct() : FULL;
        BigDecimal share = linkPct.divide(BigDecimal.valueOf(objects), 3, RoundingMode.HALF_UP);
        String key = link.getWeightMode() == WeightMode.METRIC ? "shareHintMetric" : "shareHint";
        return messageBundle.formatMessage(key, objects, share.toPlainString().replace('.', ','));
    }

    private String donorControlText(ObjectLink link) {
        if (link.getFromObject() == null && link.getFromGroup() == null) {
            return "";
        }
        DonorControl control = donorControlService.forLink(link, controlDate(link));
        return switch (control.status()) {
            case OK -> messageBundle.getMessage("donorOk");
            case UNDER -> messageBundle.formatMessage("donorUnder",
                    FormChecks.percent(control.totalPct()), FormChecks.percent(control.deviationPct()));
            case OVER -> messageBundle.formatMessage("donorOver", FormChecks.percent(control.totalPct()));
        };
    }

    private LocalDate controlDate(ObjectLink link) {
        LocalDate today = timeSource.now().toLocalDate();
        return link.getStartDate() != null && link.getStartDate().isAfter(today) ? link.getStartDate() : today;
    }
}
