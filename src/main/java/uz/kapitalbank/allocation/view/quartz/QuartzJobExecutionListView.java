package uz.kapitalbank.allocation.view.quartz;

import com.vaadin.flow.router.Route;
import io.jmix.flowui.view.LookupComponent;
import io.jmix.flowui.view.StandardListView;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import uz.kapitalbank.allocation.entity.quartz.QuartzJobExecution;
import uz.kapitalbank.allocation.view.main.MainView;

@Route(value = "quartz-job-executions", layout = MainView.class)
@ViewController(id = "alloc_QuartzJobExecution.list")
@ViewDescriptor(path = "quartz-job-execution-list-view.xml")
@LookupComponent("quartzJobExecutionsDataGrid")
public class QuartzJobExecutionListView extends StandardListView<QuartzJobExecution> {
}
