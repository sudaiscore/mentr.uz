package uz.mentr.api.notification;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import uz.mentr.api.auth.AuthenticatedPrincipal;
import uz.mentr.api.common.response.ApiResponse;
import uz.mentr.api.notification.dto.NotificationPageResponse;
import uz.mentr.api.notification.dto.NotificationPreferenceResponse;
import uz.mentr.api.notification.dto.NotificationResponse;
import uz.mentr.api.notification.dto.UpdateNotificationPreferencesRequest;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;
    private final NotificationPreferenceService notificationPreferenceService;

    @GetMapping
    @PreAuthorize("hasAnyRole('TEACHER','PARENT','STUDENT')")
    public ResponseEntity<ApiResponse<NotificationPageResponse>> list(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @RequestParam(required = false) Boolean unread,
            @RequestParam(required = false) NotificationEventType eventType,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        NotificationPageResponse response = notificationService.list(
                principal.userId(),
                eventType,
                Boolean.TRUE.equals(unread),
                page,
                size
        );
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @PatchMapping("/{id}/read")
    @PreAuthorize("hasAnyRole('TEACHER','PARENT','STUDENT')")
    public ResponseEntity<ApiResponse<NotificationResponse>> markRead(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable UUID id
    ) {
        NotificationResponse response = notificationService.markRead(principal.userId(), id);
        return ResponseEntity.ok(ApiResponse.ok(response, "Notification marked as read"));
    }

    @PatchMapping("/read-all")
    @PreAuthorize("hasAnyRole('TEACHER','PARENT','STUDENT')")
    public ResponseEntity<ApiResponse<Void>> markAllRead(
            @AuthenticationPrincipal AuthenticatedPrincipal principal
    ) {
        int updatedCount = notificationService.markAllRead(principal.userId());
        return ResponseEntity.ok(ApiResponse.ok(null, updatedCount + " notifications marked as read"));
    }

    @GetMapping("/preferences")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<List<NotificationPreferenceResponse>>> listPreferences(
            @AuthenticationPrincipal AuthenticatedPrincipal principal
    ) {
        List<NotificationPreferenceResponse> response = notificationPreferenceService.list(principal.userId());
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @PatchMapping("/preferences")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<List<NotificationPreferenceResponse>>> updatePreferences(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @Valid @RequestBody UpdateNotificationPreferencesRequest request
    ) {
        List<NotificationPreferenceResponse> response = notificationPreferenceService.update(principal.userId(), request);
        return ResponseEntity.ok(ApiResponse.ok(response, "Notification preferences updated"));
    }
}
