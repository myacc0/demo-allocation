package uz.kapitalbank.allocation.entity;

import io.jmix.core.metamodel.datatype.EnumClass;
import org.jspecify.annotations.Nullable;

public enum StepStatus implements EnumClass<String> {
    SUCCESS("SUCCESS"),
    WITH_REST("WITH_REST"),
    CONTROL_FAILED("CONTROL_FAILED"),
    FAILED("FAILED");

    private final String id;

    StepStatus(String id) {
        this.id = id;
    }

    @Override
    public String getId() {
        return id;
    }

    @Nullable
    public static StepStatus fromId(String id) {
        for (StepStatus value : StepStatus.values()) {
            if (value.getId().equals(id)) {
                return value;
            }
        }
        return null;
    }
}
