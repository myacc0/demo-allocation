package uz.kapitalbank.allocation.security;

import io.jmix.core.AccessManager;
import io.jmix.core.Metadata;
import io.jmix.core.accesscontext.CrudEntityContext;
import org.springframework.stereotype.Component;

/**
 * Entity permissions of the current user.
 */
@Component
public class EntityPermissions {

    private final AccessManager accessManager;
    private final Metadata metadata;

    public EntityPermissions(AccessManager accessManager, Metadata metadata) {
        this.accessManager = accessManager;
        this.metadata = metadata;
    }

    public boolean canUpdate(Class<?> entityClass) {
        CrudEntityContext context = new CrudEntityContext(metadata.getClass(entityClass));
        accessManager.applyRegisteredConstraints(context);
        return context.isUpdatePermitted();
    }
}
