package uz.kapitalbank.allocation.entity;

import io.jmix.core.metamodel.datatype.EnumClass;
import org.jspecify.annotations.Nullable;

public enum ModelStatus implements EnumClass<String> {
    DRAFT("DRAFT"),
    ACTIVE("ACTIVE"),
    ARCHIVE("ARCHIVE");

    private final String id;

    ModelStatus(String id) {
        this.id = id;
    }

    @Override
    public String getId() {
        return id;
    }

    @Nullable
    public static ModelStatus fromId(String id) {
        for (ModelStatus value : ModelStatus.values()) {
            if (value.getId().equals(id)) {
                return value;
            }
        }
        return null;
    }
}
