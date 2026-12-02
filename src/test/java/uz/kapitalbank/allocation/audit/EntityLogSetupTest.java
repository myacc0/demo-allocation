package uz.kapitalbank.allocation.audit;

import io.jmix.audit.entity.EntityLogItem;
import io.jmix.audit.entity.LoggedEntity;
import io.jmix.core.DataManager;
import io.jmix.core.Metadata;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import uz.kapitalbank.allocation.entity.SubjectRole;
import uz.kapitalbank.allocation.test_support.AuthenticatedAsAdmin;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ExtendWith(AuthenticatedAsAdmin.class)
@ActiveProfiles("test")
class EntityLogSetupTest {

    @Autowired
    DataManager dataManager;
    @Autowired
    Metadata metadata;

    @Test
    void settingsEntitiesAreLogged() {
        List<String> logged = dataManager.load(LoggedEntity.class).all().list().stream()
                .map(LoggedEntity::getName)
                .toList();

        assertThat(logged).containsAll(EntityLogSetup.LOGGED_ENTITIES.stream()
                .map(entityClass -> metadata.getClass(entityClass).getName())
                .toList());
    }

    @Test
    void changeOfSettingsEntityIsWrittenToLog() {
        SubjectRole role = dataManager.create(SubjectRole.class);
        role.setRoleCode("audit_" + System.nanoTime());
        role.setRoleName("Audit");
        dataManager.save(role);

        List<EntityLogItem> items = dataManager.load(EntityLogItem.class)
                .query("select e from audit_EntityLog e where e.entity = :entity")
                .parameter("entity", metadata.getClass(SubjectRole.class).getName())
                .list().stream()
                .filter(item -> role.getId().equals(item.getEntityRef().getEntityId()))
                .toList();

        assertThat(items).hasSize(1);
        assertThat(items.getFirst().getType()).isEqualTo(EntityLogItem.Type.CREATE);
    }
}
