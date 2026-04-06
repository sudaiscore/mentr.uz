package uz.mentr.api.telegram;

import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Getter
@Component
public class TelegramProperties {

    @Value("${app.telegram.bot-token:}")
    private String botToken;

    @Value("${app.telegram.bot-username:}")
    private String botUsername;

    @Value("${app.telegram.webhook-secret:}")
    private String webhookSecret;

    @Value("${app.telegram.connect-token-ttl-minutes:10}")
    private long connectTokenTtlMinutes;

    @Value("${app.telegram.app-base-url:}")
    private String appBaseUrl;

    public boolean isBotConfigured() {
        return botToken != null && !botToken.isBlank();
    }

    public boolean hasBotUsername() {
        return botUsername != null && !botUsername.isBlank();
    }

    public boolean hasWebhookSecret() {
        return webhookSecret != null && !webhookSecret.isBlank();
    }

    public boolean hasAppBaseUrl() {
        return appBaseUrl != null && !appBaseUrl.isBlank();
    }
}
