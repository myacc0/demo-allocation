package uz.kapitalbank.allocation.integration.db;

import io.jmix.core.FetchPlan;
import io.jmix.core.TimeSource;
import io.jmix.core.UnconstrainedDataManager;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import uz.kapitalbank.allocation.entity.SubjectType;
import uz.kapitalbank.allocation.entity.orgstructure.OrgStructureAssignments;
import uz.kapitalbank.allocation.entity.orgstructure.OrgStructureEmployee;
import uz.kapitalbank.allocation.entity.orgstructure.OrgStructurePosition;
import uz.kapitalbank.allocation.entity.orgstructure.OrgStructureSubdivision;
import uz.kapitalbank.allocation.integration.CodeName;
import uz.kapitalbank.allocation.integration.OrgStructureProvider;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Departments and employees from the org structure tables of the application database. Only those in effect today
 * are listed: active subdivisions without a past end date, employees not dismissed before today.
 * <p>
 * The code of an item is the id of the subdivision or employee. The name carries context in brackets:
 * <ul>
 *     <li>subdivision — {@code Name (Parent name)}, no brackets for a root subdivision;</li>
 *     <li>employee — {@code Full name (Job title, Subdivision)} of the current assignment, the latest started one
 *     when there are several; no brackets without a current assignment.</li>
 * </ul>
 * The tables are read without the security of the current user: every user who picks a subject in a link or an
 * owner of a group needs them, whatever their roles allow them to open.
 */
@Component
public class DbOrgStructureProvider implements OrgStructureProvider {

    private final UnconstrainedDataManager dataManager;
    private final TimeSource timeSource;

    public DbOrgStructureProvider(UnconstrainedDataManager dataManager, TimeSource timeSource) {
        this.dataManager = dataManager;
        this.timeSource = timeSource;
    }

    @Override
    public List<CodeName> subjects(SubjectType type) {
        LocalDate today = timeSource.now().toLocalDate();
        return type == SubjectType.EMPLOYEE ? employees(today) : departments(today);
    }

    private List<CodeName> departments(LocalDate today) {
        List<OrgStructureSubdivision> subdivisions = dataManager.load(OrgStructureSubdivision.class)
                .query("select e from OrgStructureSubdivision e"
                        + " where (e.isActive is null or e.isActive = 1)"
                        + " and (e.endDate is null or e.endDate >= :today)"
                        + " order by e.name")
                .parameter("today", today)
                .fetchPlan(plan -> plan.addFetchPlan(FetchPlan.BASE)
                        .add("parent", FetchPlan.INSTANCE_NAME))
                .list();
        return subdivisions.stream()
                .map(subdivision -> new CodeName(subdivision.getId(), withContext(nameOf(subdivision),
                        subdivision.getParent() == null ? null : subdivision.getParent().getName())))
                .toList();
    }

    private List<CodeName> employees(LocalDate today) {
        List<OrgStructureEmployee> employees = dataManager.load(OrgStructureEmployee.class)
                .query("select e from OrgStructureEmployee e"
                        + " where e.dismissalDate is null or e.dismissalDate >= :today"
                        + " order by e.fullName")
                .parameter("today", today)
                .list();
        Map<String, OrgStructurePosition> positions = currentPositions(today);
        List<CodeName> items = new ArrayList<>(employees.size());
        for (OrgStructureEmployee employee : employees) {
            OrgStructurePosition position = positions.get(employee.getId());
            String context = position == null ? null : joinNonBlank(
                    position.getJobTitle() == null ? null : position.getJobTitle().getName(),
                    position.getSubdivision() == null ? null : position.getSubdivision().getName());
            items.add(new CodeName(employee.getId(), withContext(nameOf(employee), context)));
        }
        return items;
    }

    /** The position of the current assignment of each employee, by employee id. */
    private Map<String, OrgStructurePosition> currentPositions(LocalDate today) {
        List<OrgStructureAssignments> assignments = dataManager.load(OrgStructureAssignments.class)
                .query("select e from OrgStructureAssignments e"
                        + " where e.employee is not null and e.position is not null"
                        + " and e.startDate <= :today and (e.endDate is null or e.endDate >= :today)")
                .parameter("today", today)
                .fetchPlan(plan -> plan.addFetchPlan(FetchPlan.BASE)
                        .add("employee", FetchPlan.INSTANCE_NAME)
                        .add("position", position -> position
                                .add("jobTitle", FetchPlan.INSTANCE_NAME)
                                .add("subdivision", FetchPlan.INSTANCE_NAME)))
                .list();
        Map<String, OrgStructurePosition> positions = new HashMap<>();
        assignments.stream()
                .sorted(Comparator.comparing(OrgStructureAssignments::getStartDate).reversed())
                .forEach(assignment -> positions.putIfAbsent(assignment.getEmployee().getId(), assignment.getPosition()));
        return positions;
    }

    private static String nameOf(OrgStructureSubdivision subdivision) {
        return subdivision.getName() != null ? subdivision.getName() : subdivision.getId();
    }

    private static String nameOf(OrgStructureEmployee employee) {
        if (employee.getFullName() != null) {
            return employee.getFullName();
        }
        return employee.getPersonnelNumber() != null ? employee.getPersonnelNumber() : employee.getId();
    }

    private static String withContext(String name, @Nullable String context) {
        return context == null || context.isBlank() ? name : name + " (" + context + ")";
    }

    private static @Nullable String joinNonBlank(@Nullable String jobTitle, @Nullable String subdivision) {
        String joined = Stream.of(jobTitle, subdivision)
                .filter(Objects::nonNull)
                .filter(part -> !part.isBlank())
                .collect(Collectors.joining(", "));
        return joined.isEmpty() ? null : joined;
    }
}
