package uz.mentr.api.notification.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class NotificationPreferenceResponse {

    private final String id;
    private final String targetRole;
    private final String eventType;
    private final boolean viaInApp;
    private final boolean viaTelegram;
    private final boolean enabled;
    private final String groupId;
    private final String studentId;
    private final Instant createdAt;
    private final Instant updatedAt;
}
