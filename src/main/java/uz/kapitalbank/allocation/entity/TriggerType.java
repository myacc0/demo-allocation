package uz.kapitalbank.allocation.entity;

import io.jmix.core.metamodel.datatype.EnumClass;
import org.jspecify.annotations.Nullable;

public enum TriggerType implements EnumClass<String> {
    SCHEDULE("SCHEDULE"),
    MANUAL("MANUAL");

    private final String id;

    TriggerType(String id) {
        this.id = id;
    }

    @Override
    public String getId() {
        return id;
    }

    @Nullable
    public static TriggerType fromId(String id) {
        for (TriggerType value : TriggerType.values()) {
            if (value.getId().equals(id)) {
                return value;
            }
        }
        return null;
    }
}
