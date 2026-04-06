package uz.mentr.api.messaging.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;
import uz.mentr.api.messaging.MessageType;

import java.util.List;
import java.util.UUID;

@Data
public class SendMessageRequest {

    @Size(max = 5000)
    private String body;

    private MessageType messageType = MessageType.text;

    private List<UUID> attachmentFileIds;
}
