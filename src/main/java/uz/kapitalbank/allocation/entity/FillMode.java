package uz.kapitalbank.allocation.entity;

import io.jmix.core.metamodel.datatype.EnumClass;
import org.jspecify.annotations.Nullable;

public enum FillMode implements EnumClass<String> {
    MANUAL("MANUAL"),
    AUTO("AUTO"),
    FOLDER("FOLDER");

    private final String id;

    FillMode(String id) {
        this.id = id;
    }

    @Override
    public String getId() {
        return id;
    }

    @Nullable
    public static FillMode fromId(String id) {
        for (FillMode value : FillMode.values()) {
            if (value.getId().equals(id)) {
                return value;
            }
        }
        return null;
    }
}
