package uz.mentr.api.telegram.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class TelegramConnectTokenResponse {
    private final String token;
    private final Instant expiresAt;
    private final String botUsername;
    private final String connectUrl;
}
