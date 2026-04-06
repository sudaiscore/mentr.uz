package uz.mentr.api.upload;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Locale;
import java.util.Set;

public enum UploadedFileOwnerType {
    AVATAR(
            "avatar",
            Set.of("image/jpeg", "image/png", "image/webp"),
            2L * 1024 * 1024
    ),
    HOMEWORK_ATTACHMENT(
            "homework_attachment",
            Set.of(
                    "image/jpeg",
                    "image/png",
                    "image/webp",
                    "application/pdf",
                    "application/msword",
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            ),
            10L * 1024 * 1024
    ),
    HOMEWORK_SUBMISSION(
            "homework_submission",
            Set.of(
                    "image/jpeg",
                    "image/png",
                    "image/webp",
                    "application/pdf",
                    "application/msword",
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            ),
            10L * 1024 * 1024
    ),
    MESSAGE_ATTACHMENT(
            "message_attachment",
            Set.of(
                    "image/jpeg",
                    "image/png",
                    "image/webp",
                    "application/pdf",
                    "application/msword",
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            ),
            10L * 1024 * 1024
    );

    private final String value;
    private final Set<String> allowedMimeTypes;
    private final long maxBytes;

    UploadedFileOwnerType(String value, Set<String> allowedMimeTypes, long maxBytes) {
        this.value = value;
        this.allowedMimeTypes = allowedMimeTypes;
        this.maxBytes = maxBytes;
    }

    @JsonValue
    public String getValue() {
        return value;
    }

    public Set<String> getAllowedMimeTypes() {
        return allowedMimeTypes;
    }

    public long getMaxBytes() {
        return maxBytes;
    }

    public boolean supports(String mimeType) {
        return allowedMimeTypes.contains(normalizeMimeType(mimeType));
    }

    public String normalizeMimeType(String mimeType) {
        return mimeType == null ? null : mimeType.trim().toLowerCase(Locale.ROOT);
    }

    @JsonCreator
    public static UploadedFileOwnerType fromValue(String rawValue) {
        if (rawValue != null) {
            for (UploadedFileOwnerType type : values()) {
                if (type.value.equalsIgnoreCase(rawValue.trim())) {
                    return type;
                }
            }
        }
        throw new IllegalArgumentException("Unsupported ownerType: " + rawValue);
    }
}
