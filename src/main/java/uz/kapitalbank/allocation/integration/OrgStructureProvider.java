package uz.kapitalbank.allocation.integration;

import uz.kapitalbank.allocation.entity.SubjectType;

import java.util.List;

/**
 * Departments and employees from the UMIDA org structure.
 */
public interface OrgStructureProvider {

    List<CodeName> subjects(SubjectType type);
}
