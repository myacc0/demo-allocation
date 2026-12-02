package uz.kapitalbank.allocation.entity;

import io.jmix.core.metamodel.datatype.EnumClass;
import org.jspecify.annotations.Nullable;

public enum LinkLevel implements EnumClass<String> {
    OBJECT("OBJECT"),
    GROUP("GROUP");

    private final String id;

    LinkLevel(String id) {
        this.id = id;
    }

    @Override
    public String getId() {
        return id;
    }

    @Nullable
    public static LinkLevel fromId(String id) {
        for (LinkLevel value : LinkLevel.values()) {
            if (value.getId().equals(id)) {
                return value;
            }
        }
        return null;
    }
}
