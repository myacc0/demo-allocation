package uz.kapitalbank.allocation.entity;

import io.jmix.core.metamodel.datatype.EnumClass;
import org.jspecify.annotations.Nullable;

public enum CalcKind implements EnumClass<String> {
    SCRIPT("SCRIPT"),
    FORMULA("FORMULA");

    private final String id;

    CalcKind(String id) {
        this.id = id;
    }

    @Override
    public String getId() {
        return id;
    }

    @Nullable
    public static CalcKind fromId(String id) {
        for (CalcKind value : CalcKind.values()) {
            if (value.getId().equals(id)) {
                return value;
            }
        }
        return null;
    }
}
