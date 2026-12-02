package uz.kapitalbank.allocation.entity;

import io.jmix.core.metamodel.datatype.EnumClass;
import org.jspecify.annotations.Nullable;

public enum MetricGrain implements EnumClass<String> {
    OBJECT("OBJECT"),
    LINK("LINK"),
    SUBJECT("SUBJECT"),
    TOTAL("TOTAL");

    private final String id;

    MetricGrain(String id) {
        this.id = id;
    }

    @Override
    public String getId() {
        return id;
    }

    @Nullable
    public static MetricGrain fromId(String id) {
        for (MetricGrain value : MetricGrain.values()) {
            if (value.getId().equals(id)) {
                return value;
            }
        }
        return null;
    }
}
