package uz.kapitalbank.allocation.view.calcrun;

import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.details.Details;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.router.Route;
import io.jmix.flowui.ViewNavigators;
import io.jmix.flowui.view.EditedEntityContainer;
import io.jmix.flowui.view.StandardDetailView;
import io.jmix.flowui.view.Subscribe;
import io.jmix.flowui.view.ViewComponent;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import org.springframework.beans.factory.annotation.Autowired;
import uz.kapitalbank.allocation.entity.CalcRun;
import uz.kapitalbank.allocation.entity.RunKind;
import uz.kapitalbank.allocation.view.allocresult.AllocResultListView;
import uz.kapitalbank.allocation.view.allocunallocated.AllocUnallocatedListView;
import uz.kapitalbank.allocation.view.main.MainView;

@Route(value = "alloc/runs/:id", layout = MainView.class)
@ViewController(id = "CalcRun.detail")
@ViewDescriptor(path = "calcRun-detail-view.xml")
@EditedEntityContainer("calcRunDc")
public class CalcRunDetailView extends StandardDetailView<CalcRun> {

    @ViewComponent
    private Details stepsDetails;
    @ViewComponent
    private HorizontalLayout resultActions;

    @Autowired
    private ViewNavigators viewNavigators;

    @Subscribe
    public void onInit(final InitEvent event) {
        setReadOnly(true);
    }

    @Subscribe
    public void onReady(final ReadyEvent event) {
        boolean modelRun = getEditedEntity().getRunKind() == RunKind.MODEL;
        stepsDetails.setVisible(modelRun);
        resultActions.setVisible(modelRun);
    }

    @Subscribe(id = "resultButton", subject = "clickListener")
    public void onResultButtonClick(final ClickEvent<Button> event) {
        CalcRun run = getEditedEntity();
        viewNavigators.view(this, AllocResultListView.class)
                .withAfterNavigationHandler(navigation -> navigation.getView().showRun(run))
                .navigate();
    }

    @Subscribe(id = "unallocatedButton", subject = "clickListener")
    public void onUnallocatedButtonClick(final ClickEvent<Button> event) {
        CalcRun run = getEditedEntity();
        viewNavigators.view(this, AllocUnallocatedListView.class)
                .withAfterNavigationHandler(navigation -> navigation.getView().showRun(run))
                .navigate();
    }
}
