package uz.mentr.api.notification.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import uz.mentr.api.notification.NotificationEventType;
import uz.mentr.api.user.UserRole;

import java.util.UUID;

@Data
public class NotificationPreferenceUpdateItemRequest {

    @NotNull(message = "targetRole is required")
    private UserRole targetRole;

    @NotNull(message = "eventType is required")
    private NotificationEventType eventType;

    private Boolean viaInApp;

    private Boolean viaTelegram;

    private Boolean isEnabled;

    private UUID groupId;

    private UUID studentId;
}
