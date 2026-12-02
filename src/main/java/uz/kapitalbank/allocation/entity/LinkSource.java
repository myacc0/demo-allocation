package uz.kapitalbank.allocation.entity;

import io.jmix.core.metamodel.datatype.EnumClass;
import org.jspecify.annotations.Nullable;

public enum LinkSource implements EnumClass<String> {
    OBJECT_LINK("OBJECT_LINK"),
    SUBJECT_LINK("SUBJECT_LINK");

    private final String id;

    LinkSource(String id) {
        this.id = id;
    }

    @Override
    public String getId() {
        return id;
    }

    @Nullable
    public static LinkSource fromId(String id) {
        for (LinkSource value : LinkSource.values()) {
            if (value.getId().equals(id)) {
                return value;
            }
        }
        return null;
    }
}
