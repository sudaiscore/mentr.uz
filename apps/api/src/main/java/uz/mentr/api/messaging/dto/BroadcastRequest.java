package uz.mentr.api.messaging.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import uz.mentr.api.messaging.BroadcastTargetType;

import java.util.List;
import java.util.UUID;

@Data
public class BroadcastRequest {

    @NotNull(message = "targetType is required")
    private BroadcastTargetType targetType;

    private UUID groupId;

    private List<UUID> studentIds;

    @Size(max = 5000)
    private String body;

    private List<UUID> attachmentFileIds;
}
