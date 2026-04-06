package uz.mentr.api.messaging;

import uz.mentr.api.auth.AuthenticatedPrincipal;
import uz.mentr.api.messaging.dto.*;

import java.util.UUID;

public interface MessagingService {

    ConversationPageResponse listConversations(AuthenticatedPrincipal principal, int page, int size);

    ConversationDetailResponse createOrGetDirectParentConversation(UUID teacherUserId, UUID parentId);

    ConversationDetailResponse createOrGetDirectStudentConversation(UUID teacherUserId, UUID studentId);

    ConversationDetailResponse createOrGetGroupConversation(UUID teacherUserId, UUID groupId);

    ConversationDetailResponse getConversation(AuthenticatedPrincipal principal, UUID conversationId);

    MessagePageResponse listMessages(AuthenticatedPrincipal principal, UUID conversationId, int page, int size);

    MessageResponse sendMessage(AuthenticatedPrincipal principal, UUID conversationId, SendMessageRequest request);

    BroadcastResultResponse broadcast(UUID teacherUserId, BroadcastRequest request);
}
