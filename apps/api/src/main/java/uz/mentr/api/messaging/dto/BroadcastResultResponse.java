package uz.mentr.api.messaging.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class BroadcastResultResponse {

    private final String conversationId;
    private final String messageId;
    private final String targetType;
    private final String title;
    private final int recipientCount;
    private final Instant sentAt;
}
