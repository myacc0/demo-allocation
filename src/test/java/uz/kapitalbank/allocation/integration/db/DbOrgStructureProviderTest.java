package uz.kapitalbank.allocation.integration.db;

import io.jmix.core.DataManager;
import io.jmix.core.EntitySet;
import io.jmix.core.TimeSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import uz.kapitalbank.allocation.entity.SubjectType;
import uz.kapitalbank.allocation.entity.dict.DictDataDomain;
import uz.kapitalbank.allocation.entity.orgstructure.OrgStructureAssignments;
import uz.kapitalbank.allocation.entity.orgstructure.OrgStructureEmployee;
import uz.kapitalbank.allocation.entity.orgstructure.OrgStructureJobTitle;
import uz.kapitalbank.allocation.entity.orgstructure.OrgStructurePosition;
import uz.kapitalbank.allocation.entity.orgstructure.OrgStructureSubdivision;
import uz.kapitalbank.allocation.integration.CodeName;
import uz.kapitalbank.allocation.test_support.AuthenticatedAsAdmin;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ExtendWith(AuthenticatedAsAdmin.class)
@ActiveProfiles("test")
class DbOrgStructureProviderTest {

    @Autowired
    DataManager dataManager;
    @Autowired
    TimeSource timeSource;
    @Autowired
    DbOrgStructureProvider orgStructureProvider;
    @Autowired
    DbUmidaDictionaries umidaDictionaries;

    final List<Object> created = new ArrayList<>();
    LocalDate today;
    OrgStructureSubdivision root;
    OrgStructureSubdivision child;
    OrgStructureSubdivision closed;
    OrgStructureSubdivision inactive;
    OrgStructureEmployee employee;
    OrgStructureEmployee unassigned;
    OrgStructureEmployee dismissed;

    @BeforeEach
    void setUp() {
        today = timeSource.now().toLocalDate();
        root = subdivision("Банк", null, 1, null);
        child = subdivision("Департамент ИТ", root, 1, null);
        closed = subdivision("Закрытый отдел", root, 1, today.minusDays(1));
        inactive = subdivision("Неактивный отдел", root, 0, null);
        OrgStructureJobTitle jobTitle = jobTitle("Главный специалист");
        OrgStructurePosition oldPosition = position(root, jobTitle("Стажёр"));
        OrgStructurePosition position = position(child, jobTitle);
        employee = employee("Иванов Иван", null);
        unassigned = employee("Петров Пётр", null);
        dismissed = employee("Сидоров Сидор", today.minusDays(1));
        assignment(employee, oldPosition, today.minusYears(2), today.minusYears(1));
        assignment(employee, position, today.minusYears(1), null);
        save();
    }

    @AfterEach
    void tearDown() {
        dataManager.remove(created.reversed().toArray());
    }

    @Test
    void departmentShowsParentInBrackets() {
        List<CodeName> departments = orgStructureProvider.subjects(SubjectType.DEPARTMENT);

        assertThat(departments)
                .contains(new CodeName(root.getId(), "Банк"),
                        new CodeName(child.getId(), "Департамент ИТ (Банк)"))
                .extracting(CodeName::code)
                .doesNotContain(closed.getId(), inactive.getId());
    }

    @Test
    void employeeShowsCurrentJobTitleAndDepartmentInBrackets() {
        List<CodeName> employees = orgStructureProvider.subjects(SubjectType.EMPLOYEE);

        assertThat(employees)
                .contains(new CodeName(employee.getId(), "Иванов Иван (Главный специалист, Департамент ИТ)"),
                        new CodeName(unassigned.getId(), "Петров Пётр"))
                .extracting(CodeName::code)
                .doesNotContain(dismissed.getId());
    }

    @Test
    void domainsComeFromDictionary() {
        DictDataDomain domain = dataManager.create(DictDataDomain.class);
        domain.setCode("TEST_" + System.nanoTime());
        domain.setShortName("Тестовый домен");
        domain.setAssignDate(today);
        domain = dataManager.save(domain);
        try {
            assertThat(umidaDictionaries.domains()).contains(new CodeName(domain.getCode(), "Тестовый домен"));
        } finally {
            dataManager.remove(domain);
        }
    }

    private OrgStructureSubdivision subdivision(String name, OrgStructureSubdivision parent, Integer isActive,
                                                LocalDate endDate) {
        OrgStructureSubdivision subdivision = track(dataManager.create(OrgStructureSubdivision.class));
        subdivision.setId(UUID.randomUUID().toString());
        subdivision.setName(name);
        subdivision.setParent(parent);
        subdivision.setIsActive(isActive);
        subdivision.setEndDate(endDate);
        return subdivision;
    }

    private OrgStructureJobTitle jobTitle(String name) {
        OrgStructureJobTitle jobTitle = track(dataManager.create(OrgStructureJobTitle.class));
        jobTitle.setId(UUID.randomUUID().toString());
        jobTitle.setName(name);
        return jobTitle;
    }

    private OrgStructurePosition position(OrgStructureSubdivision subdivision, OrgStructureJobTitle jobTitle) {
        OrgStructurePosition position = track(dataManager.create(OrgStructurePosition.class));
        position.setId(UUID.randomUUID().toString());
        position.setSubdivision(subdivision);
        position.setJobTitle(jobTitle);
        return position;
    }

    private OrgStructureEmployee employee(String fullName, LocalDate dismissalDate) {
        OrgStructureEmployee employee = track(dataManager.create(OrgStructureEmployee.class));
        employee.setId(UUID.randomUUID().toString());
        employee.setFullName(fullName);
        employee.setDismissalDate(dismissalDate);
        return employee;
    }

    private void assignment(OrgStructureEmployee employee, OrgStructurePosition position, LocalDate startDate,
                            LocalDate endDate) {
        OrgStructureAssignments assignment = track(dataManager.create(OrgStructureAssignments.class));
        assignment.setId(UUID.randomUUID().toString());
        assignment.setEmployee(employee);
        assignment.setPosition(position);
        assignment.setStartDate(startDate);
        assignment.setEndDate(endDate);
    }

    private <E> E track(E entity) {
        created.add(entity);
        return entity;
    }

    private void save() {
        EntitySet saved = dataManager.save(created.toArray());
        created.replaceAll(saved::get);
    }
}
