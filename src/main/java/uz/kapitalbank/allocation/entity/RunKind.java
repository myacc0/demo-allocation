package uz.kapitalbank.allocation.entity;

import io.jmix.core.metamodel.datatype.EnumClass;
import org.jspecify.annotations.Nullable;

public enum RunKind implements EnumClass<String> {
    OBJECT_LOAD("OBJECT_LOAD"),
    METRIC("METRIC"),
    MODEL("MODEL");

    private final String id;

    RunKind(String id) {
        this.id = id;
    }

    @Override
    public String getId() {
        return id;
    }

    @Nullable
    public static RunKind fromId(String id) {
        for (RunKind value : RunKind.values()) {
            if (value.getId().equals(id)) {
                return value;
            }
        }
        return null;
    }
}
