package uz.kapitalbank.allocation.audit;

import io.jmix.audit.EntityLog;
import io.jmix.audit.entity.LoggedAttribute;
import io.jmix.audit.entity.LoggedEntity;
import io.jmix.core.Metadata;
import io.jmix.core.MetadataTools;
import io.jmix.core.SaveContext;
import io.jmix.core.UnconstrainedDataManager;
import io.jmix.core.metamodel.model.MetaClass;
import io.jmix.core.metamodel.model.MetaProperty;
import io.jmix.core.security.SystemAuthenticator;
import org.springframework.boot.context.event.ApplicationStartedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import uz.kapitalbank.allocation.entity.AllocModel;
import uz.kapitalbank.allocation.entity.AllocObject;
import uz.kapitalbank.allocation.entity.AllocStep;
import uz.kapitalbank.allocation.entity.CalcPeriod;
import uz.kapitalbank.allocation.entity.LinkType;
import uz.kapitalbank.allocation.entity.Metric;
import uz.kapitalbank.allocation.entity.MetricGroup;
import uz.kapitalbank.allocation.entity.MetricValueType;
import uz.kapitalbank.allocation.entity.ObjectGroup;
import uz.kapitalbank.allocation.entity.ObjectLink;
import uz.kapitalbank.allocation.entity.SubjectLink;
import uz.kapitalbank.allocation.entity.SubjectRole;

import java.util.List;

/**
 * Turns on change logging for the settings entities of the module.
 * <p>
 * An entity is configured only once: later changes made by an administrator in the entity log
 * settings are kept.
 */
@Component
public class EntityLogSetup {

    static final List<Class<?>> LOGGED_ENTITIES = List.of(
            ObjectGroup.class, AllocObject.class, ObjectLink.class, SubjectLink.class,
            SubjectRole.class, LinkType.class, CalcPeriod.class, MetricValueType.class,
            MetricGroup.class, Metric.class, AllocModel.class, AllocStep.class);

    private final UnconstrainedDataManager dataManager;
    private final Metadata metadata;
    private final MetadataTools metadataTools;
    private final EntityLog entityLog;
    private final SystemAuthenticator systemAuthenticator;

    public EntityLogSetup(UnconstrainedDataManager dataManager, Metadata metadata, MetadataTools metadataTools,
                          EntityLog entityLog, SystemAuthenticator systemAuthenticator) {
        this.dataManager = dataManager;
        this.metadata = metadata;
        this.metadataTools = metadataTools;
        this.entityLog = entityLog;
        this.systemAuthenticator = systemAuthenticator;
    }

    @EventListener
    public void onApplicationStarted(ApplicationStartedEvent event) {
        systemAuthenticator.runWithSystem(() -> {
            SaveContext saveContext = new SaveContext();
            for (Class<?> entityClass : LOGGED_ENTITIES) {
                MetaClass metaClass = metadata.getClass(entityClass);
                if (!isConfigured(metaClass)) {
                    configure(metaClass, saveContext);
                }
            }
            if (!saveContext.getEntitiesToSave().isEmpty()) {
                dataManager.save(saveContext);
                entityLog.invalidateCache();
            }
        });
    }

    private boolean isConfigured(MetaClass metaClass) {
        return dataManager.load(LoggedEntity.class)
                .query("select e from audit_LoggedEntity e where e.name = :name")
                .parameter("name", metaClass.getName())
                .optional()
                .isPresent();
    }

    private void configure(MetaClass metaClass, SaveContext saveContext) {
        LoggedEntity loggedEntity = dataManager.create(LoggedEntity.class);
        loggedEntity.setName(metaClass.getName());
        loggedEntity.setAuto(true);
        loggedEntity.setManual(false);
        saveContext.saving(loggedEntity);
        for (MetaProperty property : metaClass.getProperties()) {
            if (isLoggable(property)) {
                LoggedAttribute attribute = dataManager.create(LoggedAttribute.class);
                attribute.setEntity(loggedEntity);
                attribute.setName(property.getName());
                saveContext.saving(attribute);
            }
        }
    }

    private boolean isLoggable(MetaProperty property) {
        return metadataTools.isJpa(property)
                && !metadataTools.isSystem(property)
                && !property.getRange().getCardinality().isMany();
    }
}
