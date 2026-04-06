package uz.mentr.api.telegram;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import uz.mentr.api.auth.AuthenticatedPrincipal;
import uz.mentr.api.common.response.ApiResponse;
import uz.mentr.api.telegram.dto.TelegramConnectTokenResponse;
import uz.mentr.api.telegram.dto.TelegramLinkStatusResponse;

@RestController
@RequestMapping("/api/v1/telegram")
@RequiredArgsConstructor
public class TelegramController {

    private final TelegramService telegramService;

    @PostMapping("/connect-token")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<TelegramConnectTokenResponse>> createConnectToken(
            @AuthenticationPrincipal AuthenticatedPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                telegramService.createConnectToken(principal.userId()),
                "Telegram connect token created"
        ));
    }

    @GetMapping("/link-status")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<TelegramLinkStatusResponse>> getLinkStatus(
            @AuthenticationPrincipal AuthenticatedPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(telegramService.getLinkStatus(principal.userId())));
    }

    @DeleteMapping("/unlink")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<TelegramLinkStatusResponse>> unlink(
            @AuthenticationPrincipal AuthenticatedPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                telegramService.unlink(principal.userId()),
                "Telegram link removed"
        ));
    }

    @PostMapping("/webhook")
    public ResponseEntity<ApiResponse<Void>> handleWebhook(
            @RequestHeader(value = "X-Telegram-Bot-Api-Secret-Token", required = false) String secretHeader,
            @RequestBody(required = false) JsonNode update
    ) {
        telegramService.handleWebhook(secretHeader, update);
        return ResponseEntity.ok(ApiResponse.ok(null));
    }
}
