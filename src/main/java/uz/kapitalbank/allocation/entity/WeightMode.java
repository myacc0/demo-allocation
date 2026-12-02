package uz.kapitalbank.allocation.entity;

import io.jmix.core.metamodel.datatype.EnumClass;
import org.jspecify.annotations.Nullable;

public enum WeightMode implements EnumClass<String> {
    FIXED_PCT("FIXED_PCT"),
    EQUAL("EQUAL"),
    METRIC("METRIC"),
    NONE("NONE");

    private final String id;

    WeightMode(String id) {
        this.id = id;
    }

    @Override
    public String getId() {
        return id;
    }

    @Nullable
    public static WeightMode fromId(String id) {
        for (WeightMode value : WeightMode.values()) {
            if (value.getId().equals(id)) {
                return value;
            }
        }
        return null;
    }
}
