package uz.mentr.api.messaging.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.List;

@Getter
@Builder
public class ConversationDetailResponse {

    private final String id;
    private final String type;
    private final String title;
    private final String groupId;
    private final String groupName;
    private final String createdByUserId;
    private final Instant createdAt;
    private final Instant updatedAt;
    private final List<ConversationParticipantResponse> participants;
}
