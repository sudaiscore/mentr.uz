package uz.mentr.api.messaging;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import uz.mentr.api.auth.AuthenticatedPrincipal;
import uz.mentr.api.common.response.ApiResponse;
import uz.mentr.api.messaging.dto.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/messages")
@RequiredArgsConstructor
public class MessagingController {

    private final MessagingService messagingService;

    @GetMapping("/conversations")
    @PreAuthorize("hasAnyRole('TEACHER','PARENT','STUDENT')")
    public ResponseEntity<ApiResponse<ConversationPageResponse>> listConversations(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                messagingService.listConversations(principal, page, size)));
    }

    @PostMapping("/conversations/direct/parent/{parentId}")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<ConversationDetailResponse>> createDirectParentConversation(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable UUID parentId
    ) {
        ConversationDetailResponse response =
                messagingService.createOrGetDirectParentConversation(principal.userId(), parentId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(response, "Direct parent conversation ready"));
    }

    @PostMapping("/conversations/direct/student/{studentId}")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<ConversationDetailResponse>> createDirectStudentConversation(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable UUID studentId
    ) {
        ConversationDetailResponse response =
                messagingService.createOrGetDirectStudentConversation(principal.userId(), studentId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(response, "Direct student conversation ready"));
    }

    @PostMapping("/conversations/group/{groupId}")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<ConversationDetailResponse>> createGroupConversation(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable UUID groupId
    ) {
        ConversationDetailResponse response =
                messagingService.createOrGetGroupConversation(principal.userId(), groupId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(response, "Group conversation ready"));
    }

    @GetMapping("/conversations/{id}")
    @PreAuthorize("hasAnyRole('TEACHER','PARENT','STUDENT')")
    public ResponseEntity<ApiResponse<ConversationDetailResponse>> getConversation(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable UUID id
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                messagingService.getConversation(principal, id)));
    }

    @GetMapping("/conversations/{id}/messages")
    @PreAuthorize("hasAnyRole('TEACHER','PARENT','STUDENT')")
    public ResponseEntity<ApiResponse<MessagePageResponse>> listMessages(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                messagingService.listMessages(principal, id, page, size)));
    }

    @PostMapping("/conversations/{id}/messages")
    @PreAuthorize("hasAnyRole('TEACHER','PARENT','STUDENT')")
    public ResponseEntity<ApiResponse<MessageResponse>> sendMessage(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable UUID id,
            @Valid @RequestBody(required = false) SendMessageRequest request
    ) {
        if (request == null) {
            request = new SendMessageRequest();
        }
        MessageResponse response = messagingService.sendMessage(principal, id, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(response, "Message sent"));
    }

    @PostMapping("/broadcast")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<BroadcastResultResponse>> broadcast(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @Valid @RequestBody BroadcastRequest request
    ) {
        BroadcastResultResponse response = messagingService.broadcast(principal.userId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(response, "Broadcast sent"));
    }
}
