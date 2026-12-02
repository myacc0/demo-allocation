package uz.kapitalbank.allocation.view.metric;

import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Pre;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.Route;
import io.jmix.core.EntityStates;
import io.jmix.core.TimeSource;
import io.jmix.core.security.CurrentAuthentication;
import io.jmix.flowui.Dialogs;
import io.jmix.flowui.Notifications;
import io.jmix.flowui.component.codeeditor.CodeEditor;
import io.jmix.flowui.component.combobox.EntityComboBox;
import io.jmix.flowui.component.datepicker.TypedDatePicker;
import io.jmix.flowui.component.textarea.JmixTextArea;
import io.jmix.flowui.model.InstanceContainer;
import io.jmix.flowui.view.EditedEntityContainer;
import io.jmix.flowui.view.MessageBundle;
import io.jmix.flowui.view.StandardDetailView;
import io.jmix.flowui.view.Subscribe;
import io.jmix.flowui.view.Target;
import io.jmix.flowui.view.ViewComponent;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import org.quartz.CronExpression;
import org.springframework.util.StringUtils;
import uz.kapitalbank.allocation.entity.CalcKind;
import uz.kapitalbank.allocation.entity.CalcRun;
import uz.kapitalbank.allocation.entity.Metric;
import uz.kapitalbank.allocation.entity.MetricGrain;
import uz.kapitalbank.allocation.entity.ObjectGroup;
import uz.kapitalbank.allocation.entity.TriggerType;
import uz.kapitalbank.allocation.integration.SqlQueryException;
import uz.kapitalbank.allocation.metric.MetricCalcResult;
import uz.kapitalbank.allocation.metric.MetricCalculator;
import uz.kapitalbank.allocation.metric.MetricConfigException;
import uz.kapitalbank.allocation.metric.MetricDependencies;
import uz.kapitalbank.allocation.run.CalcRunQueue;
import uz.kapitalbank.allocation.run.TestOutcome;
import uz.kapitalbank.allocation.security.EntityPermissions;
import uz.kapitalbank.allocation.view.FormChecks;
import uz.kapitalbank.allocation.view.main.MainView;

import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.Objects;
import java.util.stream.Collectors;

@Route(value = "alloc/metrics/:id", layout = MainView.class)
@ViewController(id = "Metric.detail")
@ViewDescriptor(path = "metric-detail-view.xml")
@EditedEntityContainer("metricDc")
public class MetricDetailView extends StandardDetailView<Metric> {

    private static final String CODE_PATTERN = "[A-Z0-9_]+";

    @ViewComponent
    private MessageBundle messageBundle;
    @ViewComponent
    private EntityComboBox<ObjectGroup> objectGroupField;
    @ViewComponent
    private EntityComboBox<ObjectGroup> linkedGroupField;
    @ViewComponent
    private CodeEditor valueSqlField;
    @ViewComponent
    private JmixTextArea formulaField;
    @ViewComponent
    private Span sqlHint;
    @ViewComponent
    private TypedDatePicker<LocalDate> periodField;
    @ViewComponent
    private Button testRunButton;
    @ViewComponent
    private Button calculateButton;

    @Autowired
    private MetricCalculator metricCalculator;
    @Autowired
    private MetricDependencies metricDependencies;
    @Autowired
    private CalcRunQueue calcRunQueue;
    @Autowired
    private CurrentAuthentication currentAuthentication;
    @Autowired
    private EntityStates entityStates;
    @Autowired
    private TimeSource timeSource;
    @Autowired
    private Dialogs dialogs;
    @Autowired
    private Notifications notifications;
    @Autowired
    private EntityPermissions entityPermissions;

    @Subscribe
    public void onReady(final ReadyEvent event) {
        periodField.setValue(timeSource.now().toLocalDate().minusMonths(1).withDayOfMonth(1));
        boolean canRun = entityPermissions.canUpdate(Metric.class);
        testRunButton.setEnabled(canRun);
        calculateButton.setEnabled(canRun);
        refreshFields();
    }

    @Subscribe(id = "metricDc", target = Target.DATA_CONTAINER)
    public void onMetricDcItemPropertyChange(final InstanceContainer.ItemPropertyChangeEvent<Metric> event) {
        if ("grain".equals(event.getProperty()) || "calcKind".equals(event.getProperty())) {
            refreshFields();
        }
    }

    @Subscribe(id = "testRunButton", subject = "clickListener")
    public void onTestRunButtonClick(final ClickEvent<Button> event) {
        LocalDate periodStart = periodStart();
        if (periodStart == null || !entityPermissions.canUpdate(Metric.class)) {
            return;
        }
        Metric metric = getEditedEntity();
        try {
            MetricCalcResult result = metricCalculator.test(metric, periodStart, periodEnd(periodStart));
            recordTest(periodStart, TestOutcome.success(result.rowsTotal(), result.rowsError(), result.executedSql()));
            showResult(result);
        } catch (SqlQueryException | MetricConfigException e) {
            recordTest(periodStart, TestOutcome.failure(metric.getValueSql(), e.getMessage()));
            notifications.create(e.getMessage()).withType(Notifications.Type.ERROR).show();
        }
    }

    private void recordTest(LocalDate periodStart, TestOutcome outcome) {
        if (!entityStates.isNew(getEditedEntity())) {
            calcRunQueue.recordMetricTest(getEditedEntity(), periodStart, periodEnd(periodStart),
                    currentAuthentication.getUser().getUsername(), outcome);
        }
    }

    @Subscribe(id = "calculateButton", subject = "clickListener")
    public void onCalculateButtonClick(final ClickEvent<Button> event) {
        LocalDate periodStart = periodStart();
        if (periodStart == null || !entityPermissions.canUpdate(Metric.class)) {
            return;
        }
        if (entityStates.isNew(getEditedEntity()) || getViewData().getDataContext().hasChanges()) {
            notifications.show(messageBundle.getMessage("saveBeforeCalculate"));
            return;
        }
        CalcRun run = calcRunQueue.enqueueMetric(getEditedEntity(), periodStart, periodEnd(periodStart),
                TriggerType.MANUAL, currentAuthentication.getUser().getUsername());
        notifications.create(messageBundle.formatMessage("calculationQueued", run.getSysCode()))
                .withType(Notifications.Type.SUCCESS)
                .show();
    }

    @Subscribe
    public void onValidation(final ValidationEvent event) {
        Metric metric = getEditedEntity();
        if (metric.getMetricCode() != null && !metric.getMetricCode().matches(CODE_PATTERN)) {
            event.getErrors().add(messageBundle.getMessage("codeFormat"));
        }
        if (needsObjectGroup(metric.getGrain()) && metric.getObjectGroup() == null) {
            event.getErrors().add(messageBundle.getMessage("objectGroupRequired"));
        }
        if (metric.getGrain() == MetricGrain.LINK && metric.getLinkedGroup() == null) {
            event.getErrors().add(messageBundle.getMessage("linkedGroupRequired"));
        }
        if (StringUtils.hasText(metric.getScheduleCron()) && !CronExpression.isValidExpression(metric.getScheduleCron())) {
            event.getErrors().add(messageBundle.getMessage("scheduleInvalid"));
        }
        if (metric.getCalcKind() == CalcKind.SCRIPT && !StringUtils.hasText(metric.getValueSql())) {
            event.getErrors().add(messageBundle.getMessage("sqlRequired"));
        }
        if (metric.getCalcKind() == CalcKind.FORMULA) {
            try {
                metricDependencies.resolve(metric);
            } catch (MetricConfigException e) {
                event.getErrors().add(e.getMessage());
            }
        }
        if (FormChecks.endsBeforeStart(metric.getStartDate(), metric.getEndDate())) {
            event.getErrors().add(messageBundle.getMessage("endBeforeStart"));
        }
    }

    private void refreshFields() {
        Metric metric = getEditedEntity();
        boolean formula = metric.getCalcKind() == CalcKind.FORMULA;
        valueSqlField.setVisible(!formula);
        formulaField.setVisible(formula);
        objectGroupField.setVisible(needsObjectGroup(metric.getGrain()));
        linkedGroupField.setVisible(metric.getGrain() == MetricGrain.LINK);
        sqlHint.setVisible(!formula);
        sqlHint.setText(metric.getGrain() == null ? "" : messageBundle.formatMessage("sqlHint",
                messageBundle.getMessage("sqlColumns." + metric.getGrain().getId())));
    }

    @Nullable
    private LocalDate periodStart() {
        if (periodField.getValue() == null) {
            notifications.show(messageBundle.getMessage("periodRequired"));
            return null;
        }
        return periodField.getValue().withDayOfMonth(1);
    }

    private static LocalDate periodEnd(LocalDate periodStart) {
        return periodStart.with(TemporalAdjusters.lastDayOfMonth());
    }

    private static boolean needsObjectGroup(@Nullable MetricGrain grain) {
        return grain == MetricGrain.OBJECT || grain == MetricGrain.LINK;
    }

    private void showResult(MetricCalcResult result) {
        String rows = result.preview().stream()
                .map(row -> String.join("  ", text(row.periodStart()), text(row.objectCode()),
                        text(row.linkedObjectCode()), text(row.subjectCode()),
                        row.value() == null ? "" : row.value().stripTrailingZeros().toPlainString(),
                        row.error() == null ? "" : "— " + row.error()).trim())
                .collect(Collectors.joining("\n"));
        Div content = new Div(
                new Paragraph(messageBundle.formatMessage("testSummary", result.rowsTotal(), result.rowsValid(),
                        result.rowsError())),
                new Pre(rows.isEmpty() ? messageBundle.getMessage("testNoRows") : rows));
        dialogs.createMessageDialog()
                .withHeader(messageBundle.getMessage("testRun"))
                .withContent(content)
                .withWidth("60em")
                .open();
    }

    private static String text(@Nullable Object value) {
        return Objects.toString(value, "");
    }
}
