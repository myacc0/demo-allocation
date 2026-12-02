package uz.kapitalbank.allocation.entity;

import io.jmix.core.metamodel.datatype.EnumClass;
import org.jspecify.annotations.Nullable;

public enum SubjectType implements EnumClass<String> {
    DEPARTMENT("DEPARTMENT"),
    EMPLOYEE("EMPLOYEE");

    private final String id;

    SubjectType(String id) {
        this.id = id;
    }

    @Override
    public String getId() {
        return id;
    }

    @Nullable
    public static SubjectType fromId(String id) {
        for (SubjectType value : SubjectType.values()) {
            if (value.getId().equals(id)) {
                return value;
            }
        }
        return null;
    }
}
