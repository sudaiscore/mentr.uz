package uz.mentr.api.messaging;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Locale;

public enum ConversationType {
    direct_teacher_parent,
    direct_teacher_student,
    group_chat,
    broadcast;

    @JsonValue
    public String toApiValue() {
        return name().toUpperCase(Locale.ROOT);
    }

    @JsonCreator
    public static ConversationType fromValue(String rawValue) {
        if (rawValue != null) {
            String normalized = rawValue.trim().toLowerCase(Locale.ROOT);
            for (ConversationType type : values()) {
                if (type.name().equals(normalized)) {
                    return type;
                }
            }
        }
        throw new IllegalArgumentException("Unsupported conversation type: " + rawValue);
    }
}
