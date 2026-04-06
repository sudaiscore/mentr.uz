package uz.mentr.api.messaging.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class ConversationParticipantResponse {

    private final String id;
    private final String userId;
    private final String role;
    private final String profileId;
    private final String displayName;
    private final Instant joinedAt;
    private final String lastReadMessageId;
    private final boolean muted;
}
