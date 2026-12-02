package uz.kapitalbank.allocation.view;

import com.vaadin.flow.component.Component;
import io.jmix.flowui.ViewNavigators;
import io.jmix.flowui.component.grid.DataGrid;
import io.jmix.flowui.kit.component.button.JmixButton;
import io.jmix.flowui.testassist.FlowuiTestAssistConfiguration;
import io.jmix.flowui.testassist.UiTest;
import io.jmix.flowui.testassist.UiTestUtils;
import io.jmix.flowui.view.View;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import uz.kapitalbank.allocation.AllocationApplication;
import uz.kapitalbank.allocation.entity.AllocObject;
import io.jmix.flowui.component.combobox.JmixComboBox;
import io.jmix.core.DataManager;
import io.jmix.flowui.component.combobox.EntityComboBox;
import uz.kapitalbank.allocation.entity.ObjectGroup;
import uz.kapitalbank.allocation.entity.SubjectLink;
import uz.kapitalbank.allocation.view.allocmodel.AllocModelListView;
import uz.kapitalbank.allocation.view.allocresult.AllocResultListView;
import uz.kapitalbank.allocation.view.allocunallocated.AllocUnallocatedListView;
import uz.kapitalbank.allocation.view.calcperiod.CalcPeriodListView;
import uz.kapitalbank.allocation.view.calcrun.CalcRunListView;
import uz.kapitalbank.allocation.view.metric.MetricListView;
import uz.kapitalbank.allocation.view.metricgroup.MetricGroupListView;
import uz.kapitalbank.allocation.view.metricvalue.MetricValueListView;
import uz.kapitalbank.allocation.view.metricvaluetype.MetricValueTypeListView;
import uz.kapitalbank.allocation.view.subjectlink.SubjectLinkDetailView;
import uz.kapitalbank.allocation.view.allocobject.AllocObjectListView;
import uz.kapitalbank.allocation.view.linktype.LinkTypeListView;
import uz.kapitalbank.allocation.view.objectgroup.ObjectGroupListView;
import uz.kapitalbank.allocation.view.objectlink.ObjectLinkListView;
import uz.kapitalbank.allocation.view.subjectlink.SubjectLinkListView;
import uz.kapitalbank.allocation.view.subjectrole.SubjectRoleListView;

import static org.assertj.core.api.Assertions.assertThat;

@UiTest
@SpringBootTest(classes = {AllocationApplication.class, FlowuiTestAssistConfiguration.class})
@ActiveProfiles("test")
class AllocationViewsUiTest {

    @Autowired
    ViewNavigators viewNavigators;
    @Autowired
    DataManager dataManager;

    @ParameterizedTest
    @ValueSource(classes = {AllocObjectListView.class, ObjectGroupListView.class, ObjectLinkListView.class,
            SubjectLinkListView.class, SubjectRoleListView.class, MetricGroupListView.class, MetricListView.class, AllocModelListView.class})
    void listOpensCreateForm(Class<? extends View<?>> listViewClass) {
        View<?> listView = open(listViewClass);

        UiTestUtils.<JmixButton>getComponent(listView, "createButton").click();

        assertThat(UiTestUtils.<View<?>>getCurrentView()).isNotInstanceOf(listViewClass);
    }

    @ParameterizedTest
    @CsvSource({
            "uz.kapitalbank.allocation.view.allocobject.AllocObjectListView, allocObjectsDataGrid",
            "uz.kapitalbank.allocation.view.objectlink.ObjectLinkListView, objectLinksDataGrid",
            "uz.kapitalbank.allocation.view.subjectlink.SubjectLinkListView, subjectLinksDataGrid",
            "uz.kapitalbank.allocation.view.metric.MetricListView, metricsDataGrid",
            "uz.kapitalbank.allocation.view.allocmodel.AllocModelListView, allocModelsDataGrid"})
    void listOpensEditFormOfStoredRecord(Class<? extends View<?>> listViewClass, String gridId) {
        View<?> listView = open(listViewClass);
        DataGrid<Object> grid = UiTestUtils.getComponent(listView, gridId);

        grid.select(grid.getGenericDataView().getItems().findFirst().orElseThrow());
        UiTestUtils.<JmixButton>getComponent(listView, "editButton").click();

        assertThat(UiTestUtils.<View<?>>getCurrentView()).isNotInstanceOf(listViewClass);
    }

    @ParameterizedTest
    @ValueSource(classes = {CalcPeriodListView.class, MetricValueTypeListView.class, MetricValueListView.class,
            CalcRunListView.class, AllocResultListView.class, AllocUnallocatedListView.class})
    void readOnlyListOpens(Class<? extends View<?>> listViewClass) {
        assertThat(open(listViewClass)).isInstanceOf(listViewClass);
    }

    @Test
    void openingSubjectLinkKeepsItsSubject() {
        View<?> listView = open(SubjectLinkListView.class);
        DataGrid<SubjectLink> grid = UiTestUtils.getComponent(listView, "subjectLinksDataGrid");
        SubjectLink stored = grid.getGenericDataView().getItems().findFirst().orElseThrow();

        grid.select(stored);
        UiTestUtils.<JmixButton>getComponent(listView, "editButton").click();

        SubjectLinkDetailView detailView = UiTestUtils.getCurrentView();
        assertThat(detailView.getEditedEntity().getSubjectCode()).isEqualTo(stored.getSubjectCode());
        assertThat(detailView.getEditedEntity().getSubjectName()).isEqualTo(stored.getSubjectName());
        assertThat(UiTestUtils.<JmixComboBox<String>>getComponent(detailView, "subjectCodeField").getValue())
                .isEqualTo(stored.getSubjectCode());
    }

    @Test
    void linkTypesAreReadOnly() {
        View<?> listView = open(LinkTypeListView.class);

        assertThat(listView.getContent().getChildren().flatMap(Component::getChildren)
                .map(component -> component.getId().orElse("")))
                .doesNotContain("createButton", "removeButton");
        assertThat(UiTestUtils.<JmixButton>getComponent(listView, "readButton")).isNotNull();
    }

    @Test
    void loadedObjectCannotBeRemovedFromList() {
        View<?> listView = open(AllocObjectListView.class);
        DataGrid<AllocObject> grid = UiTestUtils.getComponent(listView, "allocObjectsDataGrid");
        EntityComboBox<ObjectGroup> groupFilter = UiTestUtils.getComponent(listView, "groupFilterField");
        JmixButton removeButton = UiTestUtils.getComponent(listView, "removeButton");

        groupFilter.setValue(group("ATM_DN"));
        grid.select(grid.getGenericDataView().getItems().findFirst().orElseThrow());
        assertThat(removeButton.isEnabled()).isFalse();

        groupFilter.setValue(group("P2P"));
        grid.select(grid.getGenericDataView().getItems().findFirst().orElseThrow());
        assertThat(removeButton.isEnabled()).isTrue();
    }

    private ObjectGroup group(String code) {
        return dataManager.load(ObjectGroup.class).query("e.groupCode = :code").parameter("code", code).one();
    }

    private View<?> open(Class<? extends View<?>> viewClass) {
        viewNavigators.view(UiTestUtils.getCurrentView(), viewClass).navigate();
        return UiTestUtils.getCurrentView();
    }
}
