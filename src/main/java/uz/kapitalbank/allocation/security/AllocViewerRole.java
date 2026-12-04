package uz.kapitalbank.allocation.security;

import io.jmix.security.model.EntityAttributePolicyAction;
import io.jmix.security.model.EntityPolicyAction;
import io.jmix.security.role.annotation.EntityAttributePolicy;
import io.jmix.security.role.annotation.EntityPolicy;
import io.jmix.security.role.annotation.ResourceRole;
import io.jmix.security.role.annotation.SpecificPolicy;
import io.jmix.securityflowui.role.UiMinimalPolicies;
import io.jmix.securityflowui.role.annotation.MenuPolicy;
import io.jmix.securityflowui.role.annotation.ViewPolicy;
import uz.kapitalbank.allocation.entity.orgstructure.OrgStructureSubdivision;
import uz.kapitalbank.allocation.entity.AllocModel;
import uz.kapitalbank.allocation.entity.AllocObject;
import uz.kapitalbank.allocation.entity.AllocResult;
import uz.kapitalbank.allocation.entity.AllocStep;
import uz.kapitalbank.allocation.entity.AllocUnallocated;
import uz.kapitalbank.allocation.entity.CalcPeriod;
import uz.kapitalbank.allocation.entity.CalcRun;
import uz.kapitalbank.allocation.entity.CalcRunStep;
import uz.kapitalbank.allocation.entity.LinkType;
import uz.kapitalbank.allocation.entity.Metric;
import uz.kapitalbank.allocation.entity.MetricGroup;
import uz.kapitalbank.allocation.entity.MetricValue;
import uz.kapitalbank.allocation.entity.MetricValueType;
import uz.kapitalbank.allocation.entity.ObjectGroup;
import uz.kapitalbank.allocation.entity.ObjectLink;
import uz.kapitalbank.allocation.entity.SubjectLink;
import uz.kapitalbank.allocation.entity.SubjectRole;

/**
 * Read-only access to all allocation settings and results.
 */
@ResourceRole(name = "Аллокация: просмотр", code = AllocViewerRole.CODE)
public interface AllocViewerRole extends UiMinimalPolicies {

    String CODE = "alloc-viewer";

    @ViewPolicy(viewIds = {"MainView", "LoginView"})
    @SpecificPolicy(resources = "ui.loginToUi")
    void login();

    @EntityPolicy(entityClass = LinkType.class, actions = EntityPolicyAction.READ)
    @EntityPolicy(entityClass = SubjectRole.class, actions = EntityPolicyAction.READ)
    @EntityPolicy(entityClass = ObjectGroup.class, actions = EntityPolicyAction.READ)
    @EntityPolicy(entityClass = AllocObject.class, actions = EntityPolicyAction.READ)
    @EntityPolicy(entityClass = ObjectLink.class, actions = EntityPolicyAction.READ)
    @EntityPolicy(entityClass = SubjectLink.class, actions = EntityPolicyAction.READ)
    @EntityPolicy(entityClass = CalcRun.class, actions = EntityPolicyAction.READ)
    @EntityPolicy(entityClass = AllocModel.class, actions = EntityPolicyAction.READ)
    @EntityPolicy(entityClass = AllocStep.class, actions = EntityPolicyAction.READ)
    @EntityPolicy(entityClass = CalcRunStep.class, actions = EntityPolicyAction.READ)
    @EntityPolicy(entityClass = AllocResult.class, actions = EntityPolicyAction.READ)
    @EntityPolicy(entityClass = AllocUnallocated.class, actions = EntityPolicyAction.READ)
    @EntityPolicy(entityClass = CalcPeriod.class, actions = EntityPolicyAction.READ)
    @EntityPolicy(entityClass = MetricValueType.class, actions = EntityPolicyAction.READ)
    @EntityPolicy(entityClass = MetricGroup.class, actions = EntityPolicyAction.READ)
    @EntityPolicy(entityClass = Metric.class, actions = EntityPolicyAction.READ)
    @EntityPolicy(entityClass = MetricValue.class, actions = EntityPolicyAction.READ)
    @EntityPolicy(entityClass = OrgStructureSubdivision.class, actions = EntityPolicyAction.READ)
    @EntityAttributePolicy(entityClass = LinkType.class, attributes = "*", action = EntityAttributePolicyAction.VIEW)
    @EntityAttributePolicy(entityClass = SubjectRole.class, attributes = "*", action = EntityAttributePolicyAction.VIEW)
    @EntityAttributePolicy(entityClass = ObjectGroup.class, attributes = "*", action = EntityAttributePolicyAction.VIEW)
    @EntityAttributePolicy(entityClass = AllocObject.class, attributes = "*", action = EntityAttributePolicyAction.VIEW)
    @EntityAttributePolicy(entityClass = ObjectLink.class, attributes = "*", action = EntityAttributePolicyAction.VIEW)
    @EntityAttributePolicy(entityClass = SubjectLink.class, attributes = "*", action = EntityAttributePolicyAction.VIEW)
    @EntityAttributePolicy(entityClass = CalcRun.class, attributes = "*", action = EntityAttributePolicyAction.VIEW)
    @EntityAttributePolicy(entityClass = AllocModel.class, attributes = "*", action = EntityAttributePolicyAction.VIEW)
    @EntityAttributePolicy(entityClass = AllocStep.class, attributes = "*", action = EntityAttributePolicyAction.VIEW)
    @EntityAttributePolicy(entityClass = CalcRunStep.class, attributes = "*", action = EntityAttributePolicyAction.VIEW)
    @EntityAttributePolicy(entityClass = AllocResult.class, attributes = "*", action = EntityAttributePolicyAction.VIEW)
    @EntityAttributePolicy(entityClass = AllocUnallocated.class, attributes = "*", action = EntityAttributePolicyAction.VIEW)
    @EntityAttributePolicy(entityClass = CalcPeriod.class, attributes = "*", action = EntityAttributePolicyAction.VIEW)
    @EntityAttributePolicy(entityClass = MetricValueType.class, attributes = "*", action = EntityAttributePolicyAction.VIEW)
    @EntityAttributePolicy(entityClass = MetricGroup.class, attributes = "*", action = EntityAttributePolicyAction.VIEW)
    @EntityAttributePolicy(entityClass = Metric.class, attributes = "*", action = EntityAttributePolicyAction.VIEW)
    @EntityAttributePolicy(entityClass = MetricValue.class, attributes = "*", action = EntityAttributePolicyAction.VIEW)
    @EntityAttributePolicy(entityClass = OrgStructureSubdivision.class, attributes = "*", action = EntityAttributePolicyAction.VIEW)
    void allocationData();

    @ViewPolicy(viewIds = {
            "LinkType.list", "LinkType.detail",
            "SubjectRole.list", "SubjectRole.detail",
            "ObjectGroup.list", "ObjectGroup.detail",
            "AllocObject.list", "AllocObject.detail",
            "ObjectLink.list", "ObjectLink.detail",
            "SubjectLink.list", "SubjectLink.detail",
            "CalcRun.list", "CalcRun.detail",
            "CalcPeriod.list", "MetricValueType.list", "MetricGroup.list", "MetricGroup.detail",
            "Metric.list", "Metric.detail", "MetricValue.list",
            "AllocModel.list", "AllocModel.detail", "AllocStep.detail", "AllocResult.list", "AllocUnallocated.list",
            "OrgStructureSubdivision.list"})
    @MenuPolicy(menuIds = {
            "AllocObject.list", "ObjectGroup.list", "SubjectRole.list", "LinkType.list",
            "ObjectLink.list", "SubjectLink.list", "CalcRun.list",
            "CalcPeriod.list", "MetricValueType.list", "MetricGroup.list", "Metric.list", "MetricValue.list",
            "AllocModel.list", "AllocResult.list", "AllocUnallocated.list"})
    void allocationViews();
}
