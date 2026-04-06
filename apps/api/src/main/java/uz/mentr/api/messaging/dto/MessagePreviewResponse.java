package uz.mentr.api.messaging.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class MessagePreviewResponse {

    private final String id;
    private final String senderUserId;
    private final String senderDisplayName;
    private final String messageType;
    private final String bodyPreview;
    private final Instant sentAt;
}
