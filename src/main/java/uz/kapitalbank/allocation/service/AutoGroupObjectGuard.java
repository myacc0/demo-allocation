package uz.kapitalbank.allocation.service;

import io.jmix.core.Id;
import io.jmix.core.Messages;
import io.jmix.core.UnconstrainedDataManager;
import io.jmix.core.event.EntityChangedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import uz.kapitalbank.allocation.entity.AllocObject;
import uz.kapitalbank.allocation.entity.FillMode;
import uz.kapitalbank.allocation.entity.ObjectGroup;

/**
 * Objects of an automatic group come from DWH, so they are closed by the load instead of being deleted.
 */
@Component
public class AutoGroupObjectGuard {

    private final UnconstrainedDataManager dataManager;
    private final Messages messages;

    public AutoGroupObjectGuard(UnconstrainedDataManager dataManager, Messages messages) {
        this.dataManager = dataManager;
        this.messages = messages;
    }

    @EventListener
    public void onObjectChanged(EntityChangedEvent<AllocObject> event) {
        if (event.getType() != EntityChangedEvent.Type.DELETED) {
            return;
        }
        Id<ObjectGroup> groupId = event.getChanges().getOldReferenceId("objectGroup");
        boolean autoGroup = groupId != null && dataManager.load(groupId).optional()
                .map(group -> group.getFillMode() == FillMode.AUTO)
                .orElse(false);
        if (autoGroup) {
            throw new IllegalStateException(messages.getMessage(AutoGroupObjectGuard.class, "deleteForbidden"));
        }
    }
}
