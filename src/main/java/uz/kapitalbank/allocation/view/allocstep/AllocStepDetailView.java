package uz.kapitalbank.allocation.view.allocstep;

import com.vaadin.flow.router.Route;
import io.jmix.flowui.component.combobox.EntityComboBox;
import io.jmix.flowui.model.InstanceContainer;
import io.jmix.flowui.view.EditedEntityContainer;
import io.jmix.flowui.view.StandardDetailView;
import io.jmix.flowui.view.Subscribe;
import io.jmix.flowui.view.Target;
import io.jmix.flowui.view.ViewComponent;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import uz.kapitalbank.allocation.entity.AllocStep;
import uz.kapitalbank.allocation.entity.AmountSource;
import uz.kapitalbank.allocation.entity.LinkSource;
import uz.kapitalbank.allocation.entity.Metric;
import uz.kapitalbank.allocation.entity.ObjectGroup;
import uz.kapitalbank.allocation.view.main.MainView;

@Route(value = "alloc/model-steps/:id", layout = MainView.class)
@ViewController(id = "AllocStep.detail")
@ViewDescriptor(path = "allocStep-detail-view.xml")
@EditedEntityContainer("allocStepDc")
public class AllocStepDetailView extends StandardDetailView<AllocStep> {

    @ViewComponent
    private EntityComboBox<ObjectGroup> fromGroupField;
    @ViewComponent
    private EntityComboBox<Metric> amountMetricField;

    @Subscribe
    public void onReady(final ReadyEvent event) {
        refreshFields();
    }

    @Subscribe(id = "allocStepDc", target = Target.DATA_CONTAINER)
    public void onAllocStepDcItemPropertyChange(final InstanceContainer.ItemPropertyChangeEvent<AllocStep> event) {
        refreshFields();
    }

    @Subscribe
    public void onBeforeSave(final BeforeSaveEvent event) {
        AllocStep step = getEditedEntity();
        if (step.getLinkSource() == LinkSource.SUBJECT_LINK) {
            step.setFromGroup(null);
        }
        if (step.getAmountSource() != AmountSource.METRIC) {
            step.setAmountMetric(null);
        }
    }

    private void refreshFields() {
        AllocStep step = getEditedEntity();
        fromGroupField.setVisible(step.getLinkSource() != LinkSource.SUBJECT_LINK);
        amountMetricField.setVisible(step.getAmountSource() == AmountSource.METRIC);
    }
}
