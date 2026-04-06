package uz.mentr.api.notification.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class UpdateNotificationPreferencesRequest {

    @Valid
    @NotEmpty(message = "preferences must not be empty")
    private List<NotificationPreferenceUpdateItemRequest> preferences;
}
