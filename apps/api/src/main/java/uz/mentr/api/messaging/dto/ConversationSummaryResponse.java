package uz.mentr.api.messaging.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class ConversationSummaryResponse {

    private final String id;
    private final String type;
    private final String title;
    private final String groupId;
    private final String groupName;
    private final Instant updatedAt;
    private final long unreadCount;
    private final MessagePreviewResponse lastMessage;
}
