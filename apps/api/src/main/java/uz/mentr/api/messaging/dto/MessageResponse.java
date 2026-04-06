package uz.mentr.api.messaging.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.List;

@Getter
@Builder
public class MessageResponse {

    private final String id;
    private final String conversationId;
    private final String senderUserId;
    private final String senderDisplayName;
    private final String senderRole;
    private final String messageType;
    private final String body;
    private final boolean pinned;
    private final Instant sentAt;
    private final Instant editedAt;
    private final Instant deletedAt;
    private final List<String> attachmentFileIds;
}
