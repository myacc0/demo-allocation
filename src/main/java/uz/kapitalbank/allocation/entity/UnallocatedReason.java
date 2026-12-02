package uz.kapitalbank.allocation.entity;

import io.jmix.core.metamodel.datatype.EnumClass;
import org.jspecify.annotations.Nullable;

public enum UnallocatedReason implements EnumClass<String> {
    NO_LINKS("NO_LINKS"),
    WEIGHT_UNDER_100("WEIGHT_UNDER_100"),
    METRIC_EMPTY("METRIC_EMPTY"),
    NO_RECEIVERS("NO_RECEIVERS");

    private final String id;

    UnallocatedReason(String id) {
        this.id = id;
    }

    @Override
    public String getId() {
        return id;
    }

    @Nullable
    public static UnallocatedReason fromId(String id) {
        for (UnallocatedReason value : UnallocatedReason.values()) {
            if (value.getId().equals(id)) {
                return value;
            }
        }
        return null;
    }
}
