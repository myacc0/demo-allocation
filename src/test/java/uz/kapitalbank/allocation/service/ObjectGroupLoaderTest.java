package uz.kapitalbank.allocation.service;

import io.jmix.core.DataManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import uz.kapitalbank.allocation.entity.AllocObject;
import uz.kapitalbank.allocation.entity.FillMode;
import uz.kapitalbank.allocation.entity.ObjectGroup;
import uz.kapitalbank.allocation.integration.DataSourceCatalog;
import uz.kapitalbank.allocation.integration.SqlQuery;
import uz.kapitalbank.allocation.integration.SqlQueryException;
import uz.kapitalbank.allocation.integration.SqlQueryResult;
import uz.kapitalbank.allocation.integration.SqlQueryRunner;
import uz.kapitalbank.allocation.test_support.AuthenticatedAsAdmin;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest
@ExtendWith(AuthenticatedAsAdmin.class)
@ActiveProfiles("test")
class ObjectGroupLoaderTest {

    @Autowired
    DataManager dataManager;
    @Autowired
    ObjectGroupLoader loader;
    @MockitoBean
    SqlQueryRunner sqlQueryRunner;

    ObjectGroup group;

    @BeforeEach
    void setUp() {
        group = dataManager.create(ObjectGroup.class);
        group.setGroupCode("TEST_" + System.nanoTime());
        group.setGroupName("Тестовая авто-группа");
        group.setFillMode(FillMode.AUTO);
        group.setLoadSql("select 1");
        group = dataManager.save(group);
        saveObject("A", "Объект A", null);
        saveObject("B", "Объект B", null);
        saveObject("C", "Объект C", LocalDate.of(2025, 1, 31));

        when(sqlQueryRunner.run(any())).thenReturn(new SqlQueryResult(
                List.of("object_code", "object_name"),
                List.of(row("A", "Объект A"), row("C", "Объект C"), row("D", "Объект D"),
                        row("", "Без кода"), row("D", "Дубль D")),
                "select 1"));
    }

    @Test
    void groupGetsSystemCode() {
        assertThat(group.getSysCode()).matches("OBG-\\d{6}");
    }

    @Test
    void previewCountsChangesWithoutSaving() {
        ObjectLoadResult result = loader.preview(group, group.getLoadSql());

        assertThat(result.created()).isEqualTo(1);
        assertThat(result.closed()).isEqualTo(1);
        assertThat(result.reopened()).isEqualTo(1);
        assertThat(result.updated()).isZero();
        assertThat(result.errors()).isEqualTo(2);
        assertThat(objectsByCode()).containsOnlyKeys("A", "B", "C");
    }

    @Test
    void loadQueryRunsInStarRocks() {
        loader.preview(group, "select 2");

        ArgumentCaptor<SqlQuery> query = ArgumentCaptor.forClass(SqlQuery.class);
        verify(sqlQueryRunner, atLeastOnce()).run(query.capture());
        assertThat(query.getValue().dataSourceCode()).isEqualTo(DataSourceCatalog.STARROCKS_SOURCE);
        assertThat(query.getValue().sql()).isEqualTo("select 2");
    }

    @Test
    void loadCreatesClosesAndReopensObjects() {
        loader.load(group);

        Map<String, AllocObject> objects = objectsByCode();
        assertThat(objects).containsOnlyKeys("A", "B", "C", "D");
        assertThat(objects.get("A").getEndDate()).isNull();
        assertThat(objects.get("B").getEndDate()).isNotNull();
        assertThat(objects.get("C").getEndDate()).isNull();
        assertThat(objects.get("D").getSysCode()).matches("OBJ-\\d{6}");
        ObjectGroup reloaded = dataManager.load(ObjectGroup.class).id(group.getId()).one();
        assertThat(reloaded.getLastSyncStatus()).isEqualTo(ObjectGroupLoader.STATUS_SUCCESS);
    }

    @Test
    void reopenedObjectKeepsItsStartDate() {
        loader.load(group);

        assertThat(objectsByCode().get("C").getStartDate()).isEqualTo(LocalDate.of(2025, 1, 1));
    }

    @Test
    void rowWithErrorDoesNotCloseExistingObject() {
        when(sqlQueryRunner.run(any())).thenReturn(new SqlQueryResult(
                List.of("object_code", "object_name", "end_date"),
                List.of(row("A", ""), withUnparsableEndDate(row("B", "Объект B"))),
                "select 1"));

        ObjectLoadResult result = loader.load(group);

        assertThat(result.errors()).isEqualTo(2);
        assertThat(result.closed()).isZero();
        assertThat(objectsByCode().get("A").getEndDate()).isNull();
        assertThat(objectsByCode().get("B").getEndDate()).isNull();
    }

    @Test
    void queryWithoutMandatoryColumnsIsRejected() {
        when(sqlQueryRunner.run(any())).thenReturn(new SqlQueryResult(
                List.of("code", "object_name"), List.of(), "select 1"));

        assertThatThrownBy(() -> loader.load(group)).isInstanceOf(SqlQueryException.class);

        assertThat(objectsByCode().get("A").getEndDate()).isNull();
        ObjectGroup reloaded = dataManager.load(ObjectGroup.class).id(group.getId()).one();
        assertThat(reloaded.getLastSyncStatus()).isEqualTo(ObjectGroupLoader.STATUS_FAILED);
    }

    @Test
    void manualGroupIsNotLoaded() {
        group.setFillMode(FillMode.MANUAL);
        group = dataManager.save(group);

        assertThatThrownBy(() -> loader.load(group)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void autoGroupObjectCannotBeDeleted() {
        AllocObject object = objectsByCode().get("A");

        assertThatThrownBy(() -> dataManager.remove(object)).isInstanceOf(IllegalStateException.class);
    }

    private void saveObject(String code, String name, LocalDate endDate) {
        AllocObject object = dataManager.create(AllocObject.class);
        object.setObjectGroup(group);
        object.setObjectCode(code);
        object.setObjectName(name);
        object.setStartDate(LocalDate.of(2025, 1, 1));
        object.setEndDate(endDate);
        dataManager.saveWithoutReload(object);
    }

    private Map<String, AllocObject> objectsByCode() {
        Map<String, AllocObject> result = new HashMap<>();
        dataManager.load(AllocObject.class)
                .query("select e from AllocObject e where e.objectGroup = :group")
                .parameter("group", group)
                .list()
                .forEach(object -> result.put(object.getObjectCode(), object));
        return result;
    }

    private static Map<String, Object> withUnparsableEndDate(Map<String, Object> row) {
        row.put("end_date", "не дата");
        return row;
    }

    private static Map<String, Object> row(String code, String name) {
        Map<String, Object> row = new HashMap<>();
        row.put("object_code", code);
        row.put("object_name", name);
        return row;
    }
}
