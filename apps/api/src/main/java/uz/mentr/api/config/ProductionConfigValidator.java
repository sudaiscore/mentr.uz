package uz.mentr.api.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class ProductionConfigValidator implements ApplicationRunner {

    private final Environment environment;

    @Value("${app.jwt.secret}")
    private String jwtSecret;

    @Value("${app.cors.allowed-origins:http://localhost:3000}")
    private List<String> allowedOrigins;

    @Value("${app.files.supabase.url:}")
    private String supabaseUrl;

    @Value("${app.files.supabase.service-role-key:}")
    private String supabaseServiceRoleKey;

    @Value("${app.files.supabase.default-bucket:}")
    private String supabaseDefaultBucket;

    @Value("${app.telegram.bot-token:}")
    private String telegramBotToken;

    @Value("${app.telegram.webhook-secret:}")
    private String telegramWebhookSecret;

    @Value("${app.telegram.app-base-url:}")
    private String appBaseUrl;

    @Override
    public void run(ApplicationArguments args) {
        if (!environment.acceptsProfiles(Profiles.of("prod"))) {
            return;
        }

        List<String> errors = new ArrayList<>();

        if (!StringUtils.hasText(jwtSecret) || jwtSecret.length() < 32 || jwtSecret.contains("CHANGE_ME")) {
            errors.add("JWT_SECRET must be set to a strong non-placeholder value with at least 32 characters");
        }

        if (allowedOrigins == null || allowedOrigins.isEmpty()) {
            errors.add("CORS_ALLOWED_ORIGINS must contain at least one explicit frontend origin");
        } else {
            if (allowedOrigins.stream().anyMatch(origin -> origin != null && origin.contains("*"))) {
                errors.add("CORS_ALLOWED_ORIGINS must not contain wildcard origins in production");
            }
            if (allowedOrigins.stream().anyMatch(this::isLocalOrigin)) {
                errors.add("CORS_ALLOWED_ORIGINS must not point to localhost or 127.0.0.1 in production");
            }
        }

        boolean hasSupabaseAny = hasText(supabaseUrl) || hasText(supabaseServiceRoleKey) || hasText(supabaseDefaultBucket);
        boolean hasSupabaseAll = hasText(supabaseUrl) && hasText(supabaseServiceRoleKey) && hasText(supabaseDefaultBucket);
        if (hasSupabaseAny && !hasSupabaseAll) {
            errors.add("SUPABASE_URL, SUPABASE_SERVICE_ROLE_KEY, and SUPABASE_STORAGE_BUCKET must either all be set or all be blank");
        }

        if (hasText(telegramBotToken) && !hasText(telegramWebhookSecret)) {
            errors.add("TELEGRAM_WEBHOOK_SECRET is required when TELEGRAM_BOT_TOKEN is configured");
        }
        if (hasText(telegramBotToken) && !hasText(appBaseUrl)) {
            errors.add("APP_BASE_URL is required when TELEGRAM_BOT_TOKEN is configured");
        }

        if (!errors.isEmpty()) {
            throw new IllegalStateException("Production configuration validation failed:\n - "
                    + String.join("\n - ", errors));
        }

        log.info("Production configuration validation passed");
    }

    private boolean isLocalOrigin(String origin) {
        if (!hasText(origin)) {
            return false;
        }
        String normalized = origin.toLowerCase();
        return normalized.contains("localhost") || normalized.contains("127.0.0.1");
    }

    private boolean hasText(String value) {
        return StringUtils.hasText(value);
    }
}
