package uz.mentr.api.telegram;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import uz.mentr.api.common.exception.ApiException;
import uz.mentr.api.notification.Notification;
import uz.mentr.api.notification.NotificationChannel;
import uz.mentr.api.notification.NotificationDeliveryLog;
import uz.mentr.api.notification.NotificationDeliveryLogRepository;
import uz.mentr.api.notification.NotificationDeliveryStatus;
import uz.mentr.api.notification.NotificationPreferenceService;
import uz.mentr.api.telegram.dto.TelegramConnectTokenResponse;
import uz.mentr.api.telegram.dto.TelegramLinkStatusResponse;
import uz.mentr.api.user.User;
import uz.mentr.api.user.UserRepository;
import uz.mentr.api.user.UserRole;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class TelegramServiceImpl implements TelegramService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final UserTelegramLinkRepository userTelegramLinkRepository;
    private final TelegramConnectTokenRepository telegramConnectTokenRepository;
    private final NotificationPreferenceService notificationPreferenceService;
    private final NotificationDeliveryLogRepository notificationDeliveryLogRepository;
    private final TelegramProperties telegramProperties;
    private final ObjectMapper objectMapper;

    private final RestClient restClient = RestClient.create();

    @Override
    @Transactional
    public TelegramConnectTokenResponse createConnectToken(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("User not found"));

        telegramConnectTokenRepository.deleteByUser_Id(userId);
        telegramConnectTokenRepository.deleteByExpiresAtBefore(Instant.now().minus(1, ChronoUnit.HOURS));

        String rawToken = generateRawToken();
        TelegramConnectToken token = new TelegramConnectToken();
        token.setUser(user);
        token.setTokenHash(hashToken(rawToken));
        token.setExpiresAt(Instant.now().plus(telegramProperties.getConnectTokenTtlMinutes(), ChronoUnit.MINUTES));
        telegramConnectTokenRepository.save(token);

        return TelegramConnectTokenResponse.builder()
                .token(rawToken)
                .expiresAt(token.getExpiresAt())
                .botUsername(normalizeBlank(telegramProperties.getBotUsername()))
                .connectUrl(buildConnectUrl(rawToken))
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public TelegramLinkStatusResponse getLinkStatus(UUID userId) {
        return toStatusResponse(userTelegramLinkRepository.findByUser_IdAndIsActiveTrue(userId).orElse(null));
    }

    @Override
    @Transactional
    public TelegramLinkStatusResponse unlink(UUID userId) {
        userTelegramLinkRepository.findByUser_Id(userId).ifPresent(link -> {
            if (link.isActive()) {
                link.setActive(false);
                userTelegramLinkRepository.save(link);
            }
        });
        return TelegramLinkStatusResponse.builder()
                .linked(false)
                .botUsername(normalizeBlank(telegramProperties.getBotUsername()))
                .telegramUsername(null)
                .firstName(null)
                .linkedAt(null)
                .build();
    }

    @Override
    @Transactional
    public void handleWebhook(String secretHeader, JsonNode update) {
        validateWebhookSecret(secretHeader);
        if (update == null || update.isNull()) {
            return;
        }

        JsonNode message = update.path("message");
        if (message.isMissingNode() || !message.isObject()) {
            return;
        }

        String text = normalizeBlank(message.path("text").asText(null));
        if (text == null || !text.startsWith("/start")) {
            return;
        }

        JsonNode from = message.path("from");
        JsonNode chat = message.path("chat");
        Long telegramUserId = from.path("id").canConvertToLong() ? from.path("id").asLong() : null;
        Long telegramChatId = chat.path("id").canConvertToLong() ? chat.path("id").asLong() : null;
        if (telegramUserId == null || telegramChatId == null) {
            return;
        }

        String[] parts = text.split("\\s+", 2);
        if (parts.length < 2 || parts[1].isBlank()) {
            sendBestEffortMessage(telegramChatId, "Link token was not found. Please start from the app again.");
            return;
        }

        TelegramConnectToken connectToken = consumeConnectToken(parts[1].trim());
        if (connectToken == null) {
            sendBestEffortMessage(telegramChatId, "This Telegram connect token is invalid or expired. Please request a new one in the app.");
            return;
        }

        User user = connectToken.getUser();
        UserTelegramLink existingByTelegram = userTelegramLinkRepository.findByTelegramUserId(telegramUserId).orElse(null);
        if (existingByTelegram != null && !existingByTelegram.getUser().getId().equals(user.getId())) {
            sendBestEffortMessage(telegramChatId, "This Telegram account is already linked to another app account.");
            return;
        }

        UserTelegramLink link = userTelegramLinkRepository.findByUser_Id(user.getId()).orElseGet(UserTelegramLink::new);
        link.setUser(user);
        link.setTelegramUserId(telegramUserId);
        link.setTelegramChatId(telegramChatId);
        link.setUsername(normalizeBlank(from.path("username").asText(null)));
        link.setFirstName(normalizeBlank(from.path("first_name").asText(null)));
        link.setActive(true);
        link.setLinkedAt(Instant.now());
        userTelegramLinkRepository.save(link);

        sendBestEffortMessage(telegramChatId, "Telegram notifications are now linked to your Mentr account.");
        log.info("Telegram linked for user {} with telegram user {}", user.getId(), telegramUserId);
    }

    @Override
    @Transactional
    public void deliverNotification(Notification notification, UserRole targetRole) {
        NotificationDeliveryLog logEntry = new NotificationDeliveryLog();
        logEntry.setNotification(notification);
        logEntry.setChannel(NotificationChannel.telegram);
        logEntry.setStatus(NotificationDeliveryStatus.pending);
        logEntry = notificationDeliveryLogRepository.save(logEntry);

        try {
            TelegramSkipReason skipReason = resolveSkipReason(notification, targetRole);
            if (skipReason != null) {
                logEntry.setStatus(NotificationDeliveryStatus.skipped);
                logEntry.setProviderResponse(providerPayload("reason", skipReason.message()));
                notificationDeliveryLogRepository.save(logEntry);
                log.info("Telegram delivery skipped for notification {}: {}", notification.getId(), skipReason.message());
                return;
            }

            UserTelegramLink link = userTelegramLinkRepository.findByUser_IdAndIsActiveTrue(notification.getUser().getId())
                    .orElseThrow(() -> ApiException.notFound("Telegram link not found"));

            JsonNode response = sendTelegramMessage(link.getTelegramChatId(), buildTelegramMessage(notification));
            logEntry.setStatus(NotificationDeliveryStatus.sent);
            logEntry.setSentAt(Instant.now());
            logEntry.setProviderResponse(response);
            notificationDeliveryLogRepository.save(logEntry);
            log.info("Telegram delivery sent for notification {} to chat {}", notification.getId(), link.getTelegramChatId());
        } catch (Exception ex) {
            logEntry.setStatus(NotificationDeliveryStatus.failed);
            logEntry.setProviderResponse(providerPayload("error", ex.getMessage()));
            notificationDeliveryLogRepository.save(logEntry);
            log.warn("Telegram delivery failed for notification {}: {}", notification.getId(), ex.getMessage());
        }
    }

    private TelegramSkipReason resolveSkipReason(Notification notification, UserRole targetRole) {
        if (notification.getTeacher() == null) {
            return new TelegramSkipReason("Teacher context missing");
        }
        if (!notificationPreferenceService.isTelegramEnabled(notification.getTeacher().getId(), targetRole, notification.getEventType())) {
            return new TelegramSkipReason("Telegram is disabled in notification preferences");
        }
        if (!telegramProperties.isBotConfigured()) {
            return new TelegramSkipReason("Telegram bot is not configured");
        }
        if (userTelegramLinkRepository.findByUser_IdAndIsActiveTrue(notification.getUser().getId()).isEmpty()) {
            return new TelegramSkipReason("User has no active Telegram link");
        }
        return null;
    }

    private TelegramLinkStatusResponse toStatusResponse(UserTelegramLink link) {
        return TelegramLinkStatusResponse.builder()
                .linked(link != null && link.isActive())
                .botUsername(normalizeBlank(telegramProperties.getBotUsername()))
                .telegramUsername(link != null ? link.getUsername() : null)
                .firstName(link != null ? link.getFirstName() : null)
                .linkedAt(link != null && link.isActive() ? link.getLinkedAt() : null)
                .build();
    }

    private String buildConnectUrl(String rawToken) {
        if (!telegramProperties.hasBotUsername()) {
            return null;
        }
        return "https://t.me/" + telegramProperties.getBotUsername() + "?start=" + rawToken;
    }

    private TelegramConnectToken consumeConnectToken(String rawToken) {
        TelegramConnectToken token = telegramConnectTokenRepository.findByTokenHash(hashToken(rawToken)).orElse(null);
        if (token == null) {
            return null;
        }
        if (token.getConsumedAt() != null || token.getExpiresAt().isBefore(Instant.now())) {
            return null;
        }
        token.setConsumedAt(Instant.now());
        return telegramConnectTokenRepository.save(token);
    }

    private void validateWebhookSecret(String secretHeader) {
        if (!telegramProperties.hasWebhookSecret()) {
            return;
        }
        if (!telegramProperties.getWebhookSecret().equals(secretHeader)) {
            throw ApiException.forbidden("Invalid Telegram webhook secret");
        }
    }

    private String buildTelegramMessage(Notification notification) {
        StringBuilder builder = new StringBuilder()
                .append(notification.getTitle())
                .append("\n\n")
                .append(notification.getBody());

        if (telegramProperties.hasAppBaseUrl()) {
            builder.append("\n\nOpen app: ").append(telegramProperties.getAppBaseUrl());
        }
        return builder.toString();
    }

    private JsonNode sendTelegramMessage(Long chatId, String text) {
        try {
            return restClient.post()
                    .uri("https://api.telegram.org/bot" + telegramProperties.getBotToken() + "/sendMessage")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "chat_id", chatId,
                            "text", text,
                            "disable_web_page_preview", true
                    ))
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RestClientResponseException ex) {
            throw ApiException.badRequest("Telegram API error: " + ex.getResponseBodyAsString());
        }
    }

    private void sendBestEffortMessage(Long chatId, String text) {
        if (!telegramProperties.isBotConfigured()) {
            return;
        }
        try {
            sendTelegramMessage(chatId, text);
        } catch (Exception ex) {
            log.debug("Telegram best-effort message failed: {}", ex.getMessage());
        }
    }

    private JsonNode providerPayload(String key, String value) {
        ObjectNode node = objectMapper.createObjectNode();
        node.put(key, value);
        return node;
    }

    private String generateRawToken() {
        byte[] bytes = new byte[24];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hashToken(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                builder.append(String.format("%02x", b));
            }
            return builder.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }

    private String normalizeBlank(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private record TelegramSkipReason(String message) {
    }
}
