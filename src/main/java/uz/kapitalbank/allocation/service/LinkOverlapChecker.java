package uz.kapitalbank.allocation.service;

import org.jspecify.annotations.Nullable;
import io.jmix.core.DataManager;
import org.springframework.stereotype.Service;
import uz.kapitalbank.allocation.entity.ObjectLink;

import java.time.LocalDate;

/**
 * Finds links that repeat the donor and the receiver of a link within an overlapping period.
 */
@Service
public class LinkOverlapChecker {

    private static final LocalDate OPEN_END = LocalDate.of(9999, 12, 31);

    private final DataManager dataManager;

    public LinkOverlapChecker(DataManager dataManager) {
        this.dataManager = dataManager;
    }

    public boolean hasOverlappingDuplicate(ObjectLink link) {
        if (link.getStartDate() == null) {
            return false;
        }
        return dataManager.load(ObjectLink.class)
                .query("select e from ObjectLink e where e.startDate <= :endDate"
                        + " and (e.endDate is null or e.endDate >= :startDate) and e.id <> :id")
                .parameter("id", link.getId())
                .parameter("startDate", link.getStartDate())
                .parameter("endDate", link.getEndDate() == null ? OPEN_END : link.getEndDate())
                .fetchPlan(plan -> plan.add("fromObject").add("fromGroup").add("toObject").add("toGroup"))
                .list()
                .stream()
                .anyMatch(other -> same(other.getFromObject(), link.getFromObject())
                        && same(other.getFromGroup(), link.getFromGroup())
                        && same(other.getToObject(), link.getToObject())
                        && same(other.getToGroup(), link.getToGroup()));
    }

    private static boolean same(@Nullable Object left, @Nullable Object right) {
        return left == null ? right == null : left.equals(right);
    }
}
