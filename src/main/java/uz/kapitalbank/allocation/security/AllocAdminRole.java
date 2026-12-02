package uz.kapitalbank.allocation.security;

import io.jmix.audit.entity.EntityLogAttr;
import io.jmix.audit.entity.EntityLogItem;
import io.jmix.audit.entity.LoggedAttribute;
import io.jmix.audit.entity.LoggedEntity;
import io.jmix.security.model.EntityAttributePolicyAction;
import io.jmix.security.model.EntityPolicyAction;
import io.jmix.security.role.annotation.EntityAttributePolicy;
import io.jmix.security.role.annotation.EntityPolicy;
import io.jmix.securityflowui.role.annotation.MenuPolicy;
import io.jmix.security.role.annotation.ResourceRole;
import io.jmix.securityflowui.role.annotation.ViewPolicy;
import uz.kapitalbank.allocation.entity.ObjectGroup;
import uz.kapitalbank.allocation.entity.SubjectRole;

/**
 * Analyst rights plus object groups with their load queries, dictionaries and the entity log.
 */
@ResourceRole(name = "Аллокация: администратор", code = AllocAdminRole.CODE)
public interface AllocAdminRole extends AllocAnalystRole {

    String CODE = "alloc-admin";

    @EntityPolicy(entityClass = ObjectGroup.class, actions = EntityPolicyAction.ALL)
    @EntityPolicy(entityClass = SubjectRole.class, actions = EntityPolicyAction.ALL)
    @EntityAttributePolicy(entityClass = ObjectGroup.class, attributes = "*", action = EntityAttributePolicyAction.MODIFY)
    @EntityAttributePolicy(entityClass = SubjectRole.class, attributes = "*", action = EntityAttributePolicyAction.MODIFY)
    void editGroupsAndDictionaries();

    @EntityPolicy(entityClass = LoggedEntity.class, actions = EntityPolicyAction.ALL)
    @EntityPolicy(entityClass = LoggedAttribute.class, actions = EntityPolicyAction.ALL)
    @EntityPolicy(entityClass = EntityLogItem.class, actions = EntityPolicyAction.READ)
    @EntityPolicy(entityClass = EntityLogAttr.class, actions = EntityPolicyAction.READ)
    @EntityAttributePolicy(entityClass = LoggedEntity.class, attributes = "*", action = EntityAttributePolicyAction.MODIFY)
    @EntityAttributePolicy(entityClass = LoggedAttribute.class, attributes = "*", action = EntityAttributePolicyAction.MODIFY)
    @EntityAttributePolicy(entityClass = EntityLogItem.class, attributes = "*", action = EntityAttributePolicyAction.VIEW)
    @EntityAttributePolicy(entityClass = EntityLogAttr.class, attributes = "*", action = EntityAttributePolicyAction.VIEW)
    @ViewPolicy(viewIds = "entityLog.view")
    @MenuPolicy(menuIds = {"audit", "entityLog.view"})
    void entityLog();
}
