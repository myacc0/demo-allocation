package uz.kapitalbank.allocation.view.allocmodel;

import com.vaadin.flow.router.Route;
import uz.kapitalbank.allocation.view.StatusBadges;
import io.jmix.flowui.view.Supply;
import io.jmix.core.Messages;
import com.vaadin.flow.data.renderer.Renderer;
import io.jmix.core.TimeSource;
import io.jmix.core.security.CurrentAuthentication;
import io.jmix.core.security.EntityOp;
import io.jmix.flowui.Notifications;
import io.jmix.flowui.action.list.ItemTrackingAction;
import io.jmix.flowui.component.datepicker.TypedDatePicker;
import io.jmix.flowui.component.grid.DataGrid;
import io.jmix.flowui.kit.action.ActionPerformedEvent;
import io.jmix.flowui.view.DialogMode;
import io.jmix.flowui.view.LookupComponent;
import io.jmix.flowui.view.MessageBundle;
import io.jmix.flowui.view.StandardListView;
import io.jmix.flowui.view.Subscribe;
import io.jmix.flowui.view.ViewComponent;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import org.springframework.beans.factory.annotation.Autowired;
import uz.kapitalbank.allocation.entity.AllocModel;
import uz.kapitalbank.allocation.entity.CalcRun;
import uz.kapitalbank.allocation.entity.ModelStatus;
import uz.kapitalbank.allocation.entity.TriggerType;
import uz.kapitalbank.allocation.run.CalcRunQueue;
import uz.kapitalbank.allocation.view.main.MainView;

import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

@Route(value = "alloc/models", layout = MainView.class)
@ViewController(id = "AllocModel.list")
@ViewDescriptor(path = "allocModel-list-view.xml")
@LookupComponent("allocModelsDataGrid")
@DialogMode(width = "64em")
public class AllocModelListView extends StandardListView<AllocModel> {

    @ViewComponent
    private DataGrid<AllocModel> allocModelsDataGrid;
    @ViewComponent("allocModelsDataGrid.runAction")
    private ItemTrackingAction<AllocModel> runAction;
    @ViewComponent
    private TypedDatePicker<LocalDate> periodField;
    @ViewComponent
    private MessageBundle messageBundle;

    @Autowired
    private CalcRunQueue calcRunQueue;
    @Autowired
    private CurrentAuthentication currentAuthentication;
    @Autowired
    private TimeSource timeSource;
    @Autowired
    private Notifications notifications;

    @Subscribe
    public void onInit(final InitEvent event) {
        runAction.setConstraintEntityOp(EntityOp.UPDATE);
        periodField.setValue(timeSource.now().toLocalDate().minusMonths(1).withDayOfMonth(1));
    }

    @Subscribe("allocModelsDataGrid.runAction")
    public void onRunAction(final ActionPerformedEvent event) {
        AllocModel model = allocModelsDataGrid.getSingleSelectedItem();
        if (model == null || periodField.getValue() == null) {
            notifications.show(messageBundle.getMessage("modelAndPeriodRequired"));
            return;
        }
        if (model.getStatus() == ModelStatus.ARCHIVE) {
            notifications.show(messageBundle.getMessage("archivedModel"));
            return;
        }
        LocalDate periodStart = periodField.getValue().withDayOfMonth(1);
        CalcRun run = calcRunQueue.enqueueModel(model, periodStart,
                periodStart.with(TemporalAdjusters.lastDayOfMonth()), TriggerType.MANUAL,
                currentAuthentication.getUser().getUsername());
        notifications.create(messageBundle.formatMessage("runQueued", run.getSysCode()))
                .withType(Notifications.Type.SUCCESS)
                .show();
    }

    @Autowired
    private Messages messages;

    @Supply(to = "allocModelsDataGrid.status", subject = "renderer")
    private Renderer<AllocModel> modelStatusRenderer() {
        return StatusBadges.renderer(messages, AllocModel::getStatus);
    }

    @Supply(to = "runningRunsDataGrid.status", subject = "renderer")
    private Renderer<CalcRun> runningStatusRenderer() {
        return StatusBadges.renderer(messages, CalcRun::getStatus);
    }

    @Supply(to = "journalRunsDataGrid.status", subject = "renderer")
    private Renderer<CalcRun> journalStatusRenderer() {
        return StatusBadges.renderer(messages, CalcRun::getStatus);
    }
}
