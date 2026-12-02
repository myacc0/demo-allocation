package uz.kapitalbank.allocation.service;

import io.jmix.core.DataManager;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Navigation over the tree of object groups.
 */
@Service
public class ObjectGroupHierarchy {

    private final DataManager dataManager;

    public ObjectGroupHierarchy(DataManager dataManager) {
        this.dataManager = dataManager;
    }

    /**
     * @return the group id followed by ids of its parents up to the root
     */
    public List<UUID> withAncestors(UUID groupId) {
        Map<UUID, UUID> parents = parents();
        List<UUID> chain = new ArrayList<>();
        UUID current = groupId;
        while (current != null && !chain.contains(current)) {
            chain.add(current);
            current = parents.get(current);
        }
        return chain;
    }

    /**
     * @return the group id and ids of all nested groups
     */
    public Set<UUID> withDescendants(UUID groupId) {
        Map<UUID, List<UUID>> children = new HashMap<>();
        parents().forEach((child, parent) -> {
            if (parent != null) {
                children.computeIfAbsent(parent, key -> new ArrayList<>()).add(child);
            }
        });
        Set<UUID> result = new HashSet<>();
        List<UUID> queue = new ArrayList<>(List.of(groupId));
        while (!queue.isEmpty()) {
            UUID current = queue.removeLast();
            if (result.add(current)) {
                queue.addAll(children.getOrDefault(current, List.of()));
            }
        }
        return result;
    }

    /**
     * @return number of objects of the group and nested groups that are active on the date
     */
    public long countActiveObjects(UUID groupId, LocalDate date) {
        return dataManager.loadValue("""
                        select count(e) from AllocObject e
                        where e.objectGroup.id in :groupIds
                          and e.startDate <= :date and (e.endDate is null or e.endDate >= :date)""", Long.class)
                .parameter("groupIds", withDescendants(groupId))
                .parameter("date", date)
                .one();
    }

    /**
     * @return number of objects directly in each group, groups without objects are absent
     */
    public Map<UUID, Long> objectCounts() {
        Map<UUID, Long> counts = new HashMap<>();
        dataManager.loadValues("select e.objectGroup.id, count(e) from AllocObject e group by e.objectGroup.id")
                .properties("groupId", "objectCount")
                .list()
                .forEach(row -> counts.put(row.getValue("groupId"), row.getValue("objectCount")));
        return counts;
    }

    private Map<UUID, UUID> parents() {
        Map<UUID, UUID> parents = new HashMap<>();
        dataManager.loadValues("select e.id, p.id from ObjectGroup e left join e.parent p")
                .properties("id", "parentId")
                .list()
                .forEach(row -> parents.put(row.getValue("id"), row.getValue("parentId")));
        return parents;
    }
}
