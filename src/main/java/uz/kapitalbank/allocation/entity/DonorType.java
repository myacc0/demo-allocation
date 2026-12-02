package uz.kapitalbank.allocation.entity;

import io.jmix.core.metamodel.datatype.EnumClass;
import org.jspecify.annotations.Nullable;

public enum DonorType implements EnumClass<String> {
    OBJECT("OBJECT"),
    SUBJECT("SUBJECT");

    private final String id;

    DonorType(String id) {
        this.id = id;
    }

    @Override
    public String getId() {
        return id;
    }

    @Nullable
    public static DonorType fromId(String id) {
        for (DonorType value : DonorType.values()) {
            if (value.getId().equals(id)) {
                return value;
            }
        }
        return null;
    }
}
