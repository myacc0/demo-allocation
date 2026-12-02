package uz.kapitalbank.allocation.entity;

import io.jmix.core.metamodel.datatype.EnumClass;
import org.jspecify.annotations.Nullable;

public enum AmountSource implements EnumClass<String> {
    METRIC("METRIC"),
    PREV_STEPS("PREV_STEPS");

    private final String id;

    AmountSource(String id) {
        this.id = id;
    }

    @Override
    public String getId() {
        return id;
    }

    @Nullable
    public static AmountSource fromId(String id) {
        for (AmountSource value : AmountSource.values()) {
            if (value.getId().equals(id)) {
                return value;
            }
        }
        return null;
    }
}
