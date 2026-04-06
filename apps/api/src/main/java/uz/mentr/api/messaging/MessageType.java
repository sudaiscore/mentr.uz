package uz.mentr.api.messaging;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Locale;

public enum MessageType {
    text,
    image,
    file,
    system;

    @JsonValue
    public String toApiValue() {
        return name().toUpperCase(Locale.ROOT);
    }

    @JsonCreator
    public static MessageType fromValue(String rawValue) {
        if (rawValue != null) {
            String normalized = rawValue.trim().toLowerCase(Locale.ROOT);
            for (MessageType type : values()) {
                if (type.name().equals(normalized)) {
                    return type;
                }
            }
        }
        throw new IllegalArgumentException("Unsupported message type: " + rawValue);
    }
}
