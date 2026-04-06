package uz.mentr.api.notification.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class NotificationResponse {

    private final String id;
    private final String eventType;
    private final String title;
    private final String body;
    private final String relatedEntityType;
    private final String relatedEntityId;
    private final String channel;
    private final boolean read;
    private final Instant readAt;
    private final Instant scheduledFor;
    private final Instant sentAt;
    private final Instant createdAt;
}
