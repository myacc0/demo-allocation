package uz.kapitalbank.allocation.view;

import com.vaadin.flow.component.Component;
import io.jmix.flowui.ViewNavigators;
import io.jmix.core.querycondition.PropertyCondition;
import io.jmix.flowui.component.grid.DataGrid;
import io.jmix.flowui.component.grid.TreeDataGrid;
import io.jmix.flowui.data.grid.ContainerTreeDataGridItems;
import io.jmix.flowui.model.HasLoader;
import io.jmix.flowui.kit.component.button.JmixButton;
import io.jmix.flowui.testassist.FlowuiTestAssistConfiguration;
import io.jmix.flowui.testassist.UiTest;
import io.jmix.flowui.testassist.UiTestUtils;
import io.jmix.flowui.view.View;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import uz.kapitalbank.allocation.AllocationApplication;
import uz.kapitalbank.allocation.entity.AllocModel;
import uz.kapitalbank.allocation.entity.AllocObject;
import uz.kapitalbank.allocation.entity.AllocStep;
import uz.kapitalbank.allocation.entity.AmountSource;
import uz.kapitalbank.allocation.entity.CalcKind;
import uz.kapitalbank.allocation.entity.CalcPeriod;
import uz.kapitalbank.allocation.entity.FillMode;
import uz.kapitalbank.allocation.entity.LinkSource;
import uz.kapitalbank.allocation.entity.LinkType;
import uz.kapitalbank.allocation.entity.Metric;
import uz.kapitalbank.allocation.entity.MetricGrain;
import uz.kapitalbank.allocation.entity.MetricGroup;
import uz.kapitalbank.allocation.entity.MetricValueType;
import uz.kapitalbank.allocation.entity.ModelStatus;
import uz.kapitalbank.allocation.entity.ObjectLink;
import uz.kapitalbank.allocation.entity.SubjectRole;
import uz.kapitalbank.allocation.entity.SubjectType;
import uz.kapitalbank.allocation.entity.WeightMode;
import uz.kapitalbank.allocation.entity.orgstructure.OrgStructureSubdivision;
import io.jmix.flowui.component.combobox.JmixComboBox;
import io.jmix.flowui.component.valuepicker.JmixValuePicker;
import io.jmix.flowui.DialogWindows;
import uz.kapitalbank.allocation.view.catalog.OrgStructureSubdivisionListView;
import io.jmix.core.DataManager;
import io.jmix.flowui.component.combobox.EntityComboBox;
import uz.kapitalbank.allocation.entity.ObjectGroup;
import uz.kapitalbank.allocation.entity.SubjectLink;
import uz.kapitalbank.allocation.view.allocmodel.AllocModelListView;
import uz.kapitalbank.allocation.view.allocresult.AllocResultListView;
import uz.kapitalbank.allocation.view.allocunallocated.AllocUnallocatedListView;
import uz.kapitalbank.allocation.view.calcperiod.CalcPeriodListView;
import uz.kapitalbank.allocation.view.calcrun.CalcRunListView;
import uz.kapitalbank.allocation.view.catalog.DictDataDomainListView;
import uz.kapitalbank.allocation.view.catalog.DictDataProductListView;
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
import uz.kapitalbank.allocation.view.starrockssync.TableSynchronizerListView;
import uz.kapitalbank.allocation.view.subjectrole.SubjectRoleListView;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@UiTest
@SpringBootTest(classes = {AllocationApplication.class, FlowuiTestAssistConfiguration.class})
@ActiveProfiles("test")
class AllocationViewsUiTest {

    @Autowired
    ViewNavigators viewNavigators;
    static final LocalDate START = LocalDate.of(2025, 1, 1);

    @Autowired
    DataManager dataManager;
    @Autowired
    DialogWindows dialogWindows;

    String suffix;
    ObjectGroup autoGroup;
    ObjectGroup manualGroup;

    /**
     * Every list the tests open gets a stored record of its own: the database holds no seed data of these entities.
     */
    @BeforeEach
    void setUp() {
        suffix = String.valueOf(System.nanoTime());
        autoGroup = saveGroup("AUTO", FillMode.AUTO);
        manualGroup = saveGroup("MANUAL", FillMode.MANUAL);
        AllocObject loaded = saveObject(autoGroup, "LOADED");
        AllocObject manual = saveObject(manualGroup, "MANUAL");

        ObjectLink objectLink = dataManager.create(ObjectLink.class);
        objectLink.setLinkType(byCode(LinkType.class, "OBJECT_OBJECT"));
        objectLink.setFromObject(manual);
        objectLink.setToObject(loaded);
        objectLink.setWeightMode(WeightMode.EQUAL);
        objectLink.setStartDate(START);
        dataManager.saveWithoutReload(objectLink);

        SubjectLink subjectLink = dataManager.create(SubjectLink.class);
        subjectLink.setSubjectType(SubjectType.DEPARTMENT);
        subjectLink.setSubjectCode("DEPT_" + suffix);
        subjectLink.setSubjectName("DEPT");
        subjectLink.setRole(dataManager.load(SubjectRole.class).query("e.roleCode = 'back_office'").one());
        subjectLink.setToGroup(manualGroup);
        subjectLink.setWeightMode(WeightMode.EQUAL);
        subjectLink.setStartDate(START);
        dataManager.saveWithoutReload(subjectLink);

        MetricGroup metricGroup = dataManager.create(MetricGroup.class);
        metricGroup.setGroupCode("MG_" + suffix);
        metricGroup.setGroupName("MG");
        metricGroup.setStartDate(START);
        Metric metric = dataManager.create(Metric.class);
        metric.setMetricCode("AMOUNT_" + suffix);
        metric.setMetricName("AMOUNT");
        metric.setMetricGroup(metricGroup);
        metric.setValueType(byCode(MetricValueType.class, "AMOUNT"));
        metric.setCalcPeriod(byCode(CalcPeriod.class, "MONTH"));
        metric.setGrain(MetricGrain.OBJECT);
        metric.setObjectGroup(manualGroup);
        metric.setCalcKind(CalcKind.SCRIPT);
        metric.setValueSql("select 1");
        metric.setStartDate(START);
        dataManager.saveWithoutReload(metricGroup, metric);

        AllocModel model = dataManager.create(AllocModel.class);
        model.setModelCode("M_" + suffix);
        model.setModelName("M");
        model.setCalcPeriod(byCode(CalcPeriod.class, "MONTH"));
        model.setStatus(ModelStatus.ACTIVE);
        model.setStartDate(START);
        AllocStep step = dataManager.create(AllocStep.class);
        step.setModel(model);
        step.setStepNo(1);
        step.setStepName("STEP");
        step.setLinkSource(LinkSource.OBJECT_LINK);
        step.setFromGroup(manualGroup);
        step.setToGroup(autoGroup);
        step.setAmountSource(AmountSource.METRIC);
        step.setAmountMetric(metric);
        dataManager.saveWithoutReload(model, step);
    }

    @ParameterizedTest
    @ValueSource(classes = {AllocObjectListView.class, ObjectGroupListView.class, ObjectLinkListView.class,
            SubjectLinkListView.class, SubjectRoleListView.class, MetricGroupListView.class, MetricListView.class, AllocModelListView.class,
            DictDataDomainListView.class, DictDataProductListView.class, TableSynchronizerListView.class})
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
        JmixValuePicker<String> departmentField = UiTestUtils.getComponent(detailView, "subjectDepartmentField");
        assertThat(departmentField.isVisible()).isTrue();
        assertThat(departmentField.getValue()).isEqualTo(stored.getSubjectCode());
        assertThat(UiTestUtils.<JmixComboBox<String>>getComponent(detailView, "subjectCodeField").isVisible())
                .isFalse();
    }

    @Test
    void subjectDepartmentIsPickedInSubdivisionTree() {
        View<?> listView = open(SubjectLinkListView.class);
        UiTestUtils.<JmixButton>getComponent(listView, "createButton").click();
        SubjectLinkDetailView detailView = UiTestUtils.getCurrentView();
        detailView.getEditedEntity().setSubjectType(SubjectType.DEPARTMENT);

        JmixValuePicker<String> departmentField = UiTestUtils.getComponent(detailView, "subjectDepartmentField");
        departmentField.getAction("lookup").actionPerform(departmentField);

        assertThat(dialogWindows.getOpenedDialogWindows().getDialogs())
                .anyMatch(dialog -> dialog instanceof OrgStructureSubdivisionListView);
    }

    @Test
    void groupOwnerIsPickedInSubdivisionTree() {
        View<?> listView = open(ObjectGroupListView.class);
        UiTestUtils.<JmixButton>getComponent(listView, "createButton").click();
        View<?> detailView = UiTestUtils.getCurrentView();

        JmixValuePicker<String> ownerField = UiTestUtils.getComponent(detailView, "ownerDeptCodeField");
        ownerField.getAction("lookup").actionPerform(ownerField);

        assertThat(dialogWindows.getOpenedDialogWindows().getDialogs())
                .anyMatch(dialog -> dialog instanceof OrgStructureSubdivisionListView);
    }

    /**
     * The column filter loads the matching subdivisions without their parents: the tree must still show them.
     */
    @Test
    void filteredSubdivisionIsShownWithoutItsParent() {
        OrgStructureSubdivision parent = dataManager.create(OrgStructureSubdivision.class);
        parent.setId("P_" + suffix);
        parent.setName("PARENT_" + suffix);
        OrgStructureSubdivision child = dataManager.create(OrgStructureSubdivision.class);
        child.setId("C_" + suffix);
        child.setName("CHILD_" + suffix);
        child.setParent(parent);
        dataManager.saveWithoutReload(parent, child);

        View<?> listView = open(OrgStructureSubdivisionListView.class);
        TreeDataGrid<OrgStructureSubdivision> grid =
                UiTestUtils.getComponent(listView, "orgStructureSubdivisionsDataGrid");
        ContainerTreeDataGridItems<OrgStructureSubdivision> items =
                (ContainerTreeDataGridItems<OrgStructureSubdivision>) grid.getItems();
        var loader = ((HasLoader) items.getContainer()).getLoader();
        loader.setCondition(PropertyCondition.contains("name", "CHILD_" + suffix));
        loader.load();

        assertThat(items.getChildren(null).map(OrgStructureSubdivision::getId)).containsExactly(child.getId());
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

        groupFilter.setValue(autoGroup);
        grid.select(grid.getGenericDataView().getItems().findFirst().orElseThrow());
        assertThat(removeButton.isEnabled()).isFalse();

        groupFilter.setValue(manualGroup);
        grid.select(grid.getGenericDataView().getItems().findFirst().orElseThrow());
        assertThat(removeButton.isEnabled()).isTrue();
    }

    private ObjectGroup saveGroup(String code, FillMode fillMode) {
        ObjectGroup group = dataManager.create(ObjectGroup.class);
        group.setGroupCode(code + "_" + suffix);
        group.setGroupName(code);
        group.setFillMode(fillMode);
        group.setLoadSql(fillMode == FillMode.AUTO ? "select 1" : null);
        group.setStartDate(START);
        return dataManager.save(group);
    }

    private AllocObject saveObject(ObjectGroup group, String code) {
        AllocObject object = dataManager.create(AllocObject.class);
        object.setObjectGroup(group);
        object.setObjectCode(code + "_" + suffix);
        object.setObjectName(code);
        object.setStartDate(START);
        return dataManager.save(object);
    }

    private <T> T byCode(Class<T> entityClass, String code) {
        return dataManager.load(entityClass).query("e.code = :code").parameter("code", code).one();
    }

    private View<?> open(Class<? extends View<?>> viewClass) {
        viewNavigators.view(UiTestUtils.getCurrentView(), viewClass).navigate();
        return UiTestUtils.getCurrentView();
    }
}
