package uz.mentr.api.messaging;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Locale;

public enum BroadcastTargetType {
    ALL_PARENTS("all_parents"),
    GROUP_PARENTS("group_parents"),
    SELECTED_STUDENTS("selected_students");

    private final String value;

    BroadcastTargetType(String value) {
        this.value = value;
    }

    @JsonValue
    public String getValue() {
        return value;
    }

    @JsonCreator
    public static BroadcastTargetType fromValue(String rawValue) {
        if (rawValue != null) {
            String normalized = rawValue.trim().toLowerCase(Locale.ROOT);
            for (BroadcastTargetType type : values()) {
                if (type.value.equals(normalized)) {
                    return type;
                }
            }
        }
        throw new IllegalArgumentException("Unsupported broadcast target type: " + rawValue);
    }
}
