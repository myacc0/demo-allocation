package uz.kapitalbank.allocation.security;

import io.jmix.security.model.EntityAttributePolicyAction;
import io.jmix.security.model.EntityPolicyAction;
import io.jmix.security.role.annotation.EntityAttributePolicy;
import io.jmix.security.role.annotation.EntityPolicy;
import io.jmix.security.role.annotation.ResourceRole;
import uz.kapitalbank.allocation.entity.AllocModel;
import uz.kapitalbank.allocation.entity.AllocObject;
import uz.kapitalbank.allocation.entity.AllocStep;
import uz.kapitalbank.allocation.entity.Metric;
import uz.kapitalbank.allocation.entity.MetricGroup;
import uz.kapitalbank.allocation.entity.ObjectLink;
import uz.kapitalbank.allocation.entity.SubjectLink;

/**
 * Viewer rights plus editing of objects and links.
 */
@ResourceRole(name = "Аллокация: аналитик", code = AllocAnalystRole.CODE)
public interface AllocAnalystRole extends AllocViewerRole {

    String CODE = "alloc-analyst";

    @EntityPolicy(entityClass = AllocObject.class, actions = EntityPolicyAction.ALL)
    @EntityPolicy(entityClass = ObjectLink.class, actions = EntityPolicyAction.ALL)
    @EntityPolicy(entityClass = SubjectLink.class, actions = EntityPolicyAction.ALL)
    @EntityPolicy(entityClass = MetricGroup.class, actions = EntityPolicyAction.ALL)
    @EntityPolicy(entityClass = Metric.class, actions = EntityPolicyAction.ALL)
    @EntityPolicy(entityClass = AllocModel.class, actions = EntityPolicyAction.ALL)
    @EntityPolicy(entityClass = AllocStep.class, actions = EntityPolicyAction.ALL)
    @EntityAttributePolicy(entityClass = AllocObject.class, attributes = "*", action = EntityAttributePolicyAction.MODIFY)
    @EntityAttributePolicy(entityClass = ObjectLink.class, attributes = "*", action = EntityAttributePolicyAction.MODIFY)
    @EntityAttributePolicy(entityClass = SubjectLink.class, attributes = "*", action = EntityAttributePolicyAction.MODIFY)
    @EntityAttributePolicy(entityClass = MetricGroup.class, attributes = "*", action = EntityAttributePolicyAction.MODIFY)
    @EntityAttributePolicy(entityClass = Metric.class, attributes = "*", action = EntityAttributePolicyAction.MODIFY)
    @EntityAttributePolicy(entityClass = AllocModel.class, attributes = "*", action = EntityAttributePolicyAction.MODIFY)
    @EntityAttributePolicy(entityClass = AllocStep.class, attributes = "*", action = EntityAttributePolicyAction.MODIFY)
    void editObjectsAndLinks();
}
