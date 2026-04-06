package uz.mentr.api.telegram.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class TelegramLinkStatusResponse {
    private final boolean linked;
    private final String botUsername;
    private final String telegramUsername;
    private final String firstName;
    private final Instant linkedAt;
}
