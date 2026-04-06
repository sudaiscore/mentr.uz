package uz.mentr.api.telegram;

import com.fasterxml.jackson.databind.JsonNode;
import uz.mentr.api.notification.Notification;
import uz.mentr.api.telegram.dto.TelegramConnectTokenResponse;
import uz.mentr.api.telegram.dto.TelegramLinkStatusResponse;
import uz.mentr.api.user.UserRole;

import java.util.UUID;

public interface TelegramService {

    TelegramConnectTokenResponse createConnectToken(UUID userId);

    TelegramLinkStatusResponse getLinkStatus(UUID userId);

    TelegramLinkStatusResponse unlink(UUID userId);

    void handleWebhook(String secretHeader, JsonNode update);

    void deliverNotification(Notification notification, UserRole targetRole);
}
