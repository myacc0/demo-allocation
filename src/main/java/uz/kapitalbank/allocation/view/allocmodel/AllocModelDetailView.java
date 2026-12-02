package uz.kapitalbank.allocation.view.allocmodel;

import com.vaadin.flow.router.Route;
import io.jmix.flowui.action.list.CreateAction;
import io.jmix.flowui.component.grid.DataGrid;
import io.jmix.flowui.kit.action.ActionPerformedEvent;
import io.jmix.flowui.model.CollectionContainer;
import io.jmix.flowui.view.EditedEntityContainer;
import io.jmix.flowui.view.MessageBundle;
import io.jmix.flowui.view.StandardDetailView;
import io.jmix.flowui.view.Subscribe;
import io.jmix.flowui.view.ViewComponent;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import org.quartz.CronExpression;
import org.springframework.util.StringUtils;
import uz.kapitalbank.allocation.entity.AllocModel;
import uz.kapitalbank.allocation.entity.AllocStep;
import uz.kapitalbank.allocation.entity.AmountSource;
import uz.kapitalbank.allocation.entity.LinkSource;
import uz.kapitalbank.allocation.entity.MetricGrain;
import uz.kapitalbank.allocation.view.FormChecks;
import uz.kapitalbank.allocation.view.main.MainView;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Route(value = "alloc/models/:id", layout = MainView.class)
@ViewController(id = "AllocModel.detail")
@ViewDescriptor(path = "allocModel-detail-view.xml")
@EditedEntityContainer("allocModelDc")
public class AllocModelDetailView extends StandardDetailView<AllocModel> {

    @ViewComponent
    private MessageBundle messageBundle;
    @ViewComponent
    private CollectionContainer<AllocStep> stepsDc;
    @ViewComponent
    private DataGrid<AllocStep> stepsDataGrid;
    @ViewComponent("stepsDataGrid.createAction")
    private CreateAction<AllocStep> createStepAction;

    @Subscribe
    public void onInit(final InitEvent event) {
        createStepAction.setInitializer(step -> step.setStepNo(stepsDc.getItems().stream()
                .mapToInt(AllocStep::getStepNo).max().orElse(0) + 1));
    }

    @Subscribe("stepsDataGrid.moveUpAction")
    public void onMoveUpAction(final ActionPerformedEvent event) {
        moveSelected(-1);
    }

    @Subscribe("stepsDataGrid.moveDownAction")
    public void onMoveDownAction(final ActionPerformedEvent event) {
        moveSelected(1);
    }

    @Subscribe
    public void onValidation(final ValidationEvent event) {
        AllocModel model = getEditedEntity();
        if (StringUtils.hasText(model.getScheduleCron()) && !CronExpression.isValidExpression(model.getScheduleCron())) {
            event.getErrors().add(messageBundle.getMessage("scheduleInvalid"));
        }
        if (FormChecks.endsBeforeStart(model.getStartDate(), model.getEndDate())) {
            event.getErrors().add(messageBundle.getMessage("endBeforeStart"));
        }
        for (AllocStep step : stepsDc.getItems()) {
            if (step.getAmountSource() == AmountSource.METRIC && step.getAmountMetric() == null) {
                event.getErrors().add(messageBundle.formatMessage("stepMetricRequired", step.getStepNo()));
            }
            if (step.getLinkSource() == LinkSource.SUBJECT_LINK && step.getAmountSource() != AmountSource.METRIC) {
                event.getErrors().add(messageBundle.formatMessage("subjectStepNeedsMetric", step.getStepNo()));
            }
            MetricGrain requiredGrain = step.getLinkSource() == LinkSource.SUBJECT_LINK ? MetricGrain.SUBJECT : MetricGrain.OBJECT;
            if (step.getAmountSource() == AmountSource.METRIC && step.getAmountMetric() != null
                    && step.getAmountMetric().getGrain() != requiredGrain) {
                event.getErrors().add(messageBundle.formatMessage("stepMetricGrain." + requiredGrain.getId(), step.getStepNo()));
            }
        }
        List<AllocStep> ordered = sortedSteps();
        if (!ordered.isEmpty() && ordered.getFirst().getAmountSource() == AmountSource.PREV_STEPS) {
            event.getErrors().add(messageBundle.formatMessage("firstStepNeedsMetric", 1));
        }
    }

    @Subscribe
    public void onBeforeSave(final BeforeSaveEvent event) {
        renumber(sortedSteps());
    }

    private void moveSelected(int shift) {
        AllocStep selected = stepsDataGrid.getSingleSelectedItem();
        List<AllocStep> steps = sortedSteps();
        int index = steps.indexOf(selected);
        int target = index + shift;
        if (selected == null || target < 0 || target >= steps.size()) {
            return;
        }
        steps.set(index, steps.get(target));
        steps.set(target, selected);
        renumber(steps);
        stepsDc.getMutableItems().sort(Comparator.comparing(AllocStep::getStepNo));
        stepsDataGrid.select(selected);
    }

    private List<AllocStep> sortedSteps() {
        return new ArrayList<>(stepsDc.getItems().stream()
                .sorted(Comparator.comparing(AllocStep::getStepNo)).toList());
    }

    private static void renumber(List<AllocStep> steps) {
        for (int i = 0; i < steps.size(); i++) {
            if (steps.get(i).getStepNo() != i + 1) {
                steps.get(i).setStepNo(i + 1);
            }
        }
    }
}
