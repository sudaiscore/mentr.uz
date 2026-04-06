package uz.mentr.api.messaging;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.mentr.api.auth.AuthenticatedPrincipal;
import uz.mentr.api.common.exception.ApiException;
import uz.mentr.api.group.Group;
import uz.mentr.api.group.GroupRepository;
import uz.mentr.api.group.GroupStudent;
import uz.mentr.api.group.GroupStudentRepository;
import uz.mentr.api.messaging.dto.*;
import uz.mentr.api.student.StudentRepository;
import uz.mentr.api.teacher.TeacherServiceImpl;
import uz.mentr.api.upload.UploadedFileOwnerType;
import uz.mentr.api.upload.UploadedFileRepository;
import uz.mentr.api.user.User;
import uz.mentr.api.user.UserRepository;
import uz.mentr.api.user.UserRole;
import uz.mentr.api.user.profile.ParentProfile;
import uz.mentr.api.user.profile.StudentProfile;
import uz.mentr.api.user.profile.TeacherProfile;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MessagingServiceImpl implements MessagingService {

    private final ConversationRepository conversationRepository;
    private final ConversationParticipantRepository conversationParticipantRepository;
    private final MessageRepository messageRepository;
    private final MessageAttachmentRepository messageAttachmentRepository;
    private final MessagingAudienceRepository messagingAudienceRepository;
    private final GroupRepository groupRepository;
    private final GroupStudentRepository groupStudentRepository;
    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final UploadedFileRepository uploadedFileRepository;
    private final TeacherServiceImpl teacherService;

    @Override
    @Transactional(readOnly = true)
    public ConversationPageResponse listConversations(AuthenticatedPrincipal principal, int page, int size) {
        PageRequest pageRequest = PageRequest.of(page, clampSize(size));

        Page<Conversation> conversationPage = principal.role() == UserRole.TEACHER
                ? conversationRepository.findByTeacherIdOrderByUpdatedAtDescCreatedAtDesc(
                        teacherService.resolveTeacher(principal.userId()).getId(),
                        pageRequest
                )
                : conversationRepository.findVisibleToUser(principal.userId(), pageRequest);

        List<ConversationSummaryResponse> content = conversationPage.getContent().stream()
                .map(conversation -> toConversationSummary(conversation, principal.userId()))
                .toList();

        return ConversationPageResponse.builder()
                .content(content)
                .page(page)
                .size(pageRequest.getPageSize())
                .totalElements(conversationPage.getTotalElements())
                .totalPages(conversationPage.getTotalPages())
                .last(conversationPage.isLast())
                .build();
    }

    @Override
    @Transactional
    public ConversationDetailResponse createOrGetDirectParentConversation(UUID teacherUserId, UUID parentId) {
        TeacherProfile teacher = teacherService.resolveTeacher(teacherUserId);
        User teacherUser = requireActiveUser(teacher.getUser(), "Teacher");
        ParentProfile parent = messagingAudienceRepository
                .findLinkedParentByTeacherIdAndParentId(teacher.getId(), parentId)
                .orElseThrow(() -> ApiException.notFound("Parent not found"));
        User parentUser = requireActiveUser(parent.getUser(), "Parent");

        Conversation conversation = findDirectConversation(
                teacher.getId(),
                ConversationType.direct_teacher_parent,
                teacherUser.getId(),
                parentUser.getId()
        ).orElseGet(() -> createConversation(
                teacher,
                ConversationType.direct_teacher_parent,
                null,
                null,
                teacherUserId,
                List.of(teacherUser, parentUser)
        ));

        return toConversationDetail(conversation, teacherUserId);
    }

    @Override
    @Transactional
    public ConversationDetailResponse createOrGetDirectStudentConversation(UUID teacherUserId, UUID studentId) {
        TeacherProfile teacher = teacherService.resolveTeacher(teacherUserId);
        User teacherUser = requireActiveUser(teacher.getUser(), "Teacher");
        StudentProfile student = studentRepository.findByIdAndTeacherId(studentId, teacher.getId())
                .orElseThrow(() -> ApiException.notFound("Student not found"));
        User studentUser = requireActiveUser(student.getUser(), "Student account");

        Conversation conversation = findDirectConversation(
                teacher.getId(),
                ConversationType.direct_teacher_student,
                teacherUser.getId(),
                studentUser.getId()
        ).orElseGet(() -> createConversation(
                teacher,
                ConversationType.direct_teacher_student,
                null,
                null,
                teacherUserId,
                List.of(teacherUser, studentUser)
        ));

        return toConversationDetail(conversation, teacherUserId);
    }

    @Override
    @Transactional
    public ConversationDetailResponse createOrGetGroupConversation(UUID teacherUserId, UUID groupId) {
        TeacherProfile teacher = teacherService.resolveTeacher(teacherUserId);
        Group group = groupRepository.findByIdAndTeacherId(groupId, teacher.getId())
                .orElseThrow(() -> ApiException.notFound("Group not found"));

        Conversation conversation = conversationRepository
                .findByTeacherIdAndTypeAndGroupId(teacher.getId(), ConversationType.group_chat, groupId)
                .orElseGet(() -> createConversation(
                        teacher,
                        ConversationType.group_chat,
                        group,
                        group.getName(),
                        teacherUserId,
                        List.of(requireActiveUser(teacher.getUser(), "Teacher"))
                ));

        syncGroupParticipants(conversation, teacher);
        return toConversationDetail(conversation, teacherUserId);
    }

    @Override
    @Transactional(readOnly = true)
    public ConversationDetailResponse getConversation(AuthenticatedPrincipal principal, UUID conversationId) {
        Conversation conversation = resolveConversation(principal, conversationId);
        return toConversationDetail(conversation, principal.userId());
    }

    @Override
    @Transactional
    public MessagePageResponse listMessages(AuthenticatedPrincipal principal, UUID conversationId, int page, int size) {
        ConversationAccess access = resolveConversationAccess(principal, conversationId);
        PageRequest pageRequest = PageRequest.of(page, clampSize(size));

        Page<Message> messagePage = messageRepository
                .findByConversationIdAndDeletedAtIsNullOrderBySentAtDesc(conversationId, pageRequest);

        if (page == 0 && access.participant() != null && !messagePage.getContent().isEmpty()) {
            access.participant().setLastReadMessageId(messagePage.getContent().get(0).getId());
            conversationParticipantRepository.save(access.participant());
        }

        return MessagePageResponse.builder()
                .content(messagePage.getContent().stream().map(this::toMessageResponse).toList())
                .page(page)
                .size(pageRequest.getPageSize())
                .totalElements(messagePage.getTotalElements())
                .totalPages(messagePage.getTotalPages())
                .last(messagePage.isLast())
                .order("DESC")
                .build();
    }

    @Override
    @Transactional
    public MessageResponse sendMessage(AuthenticatedPrincipal principal, UUID conversationId, SendMessageRequest request) {
        ConversationAccess access = resolveConversationAccess(principal, conversationId);
        assertCanSend(principal.role(), access.conversation().getType());

        User sender = requireActiveUser(
                access.participant() != null ? access.participant().getUser() : userRepository.findById(principal.userId()).orElseThrow(),
                "Sender"
        );

        List<UUID> attachmentIds = normalizeAttachmentIds(request != null ? request.getAttachmentFileIds() : null);
        validateAttachmentIds(principal.role(), principal.userId(), attachmentIds);

        MessageType messageType = request != null && request.getMessageType() != null
                ? request.getMessageType()
                : MessageType.text;
        String body = blankToNull(request != null ? request.getBody() : null);
        validateMessagePayload(messageType, body, attachmentIds);

        Message message = new Message();
        message.setConversation(access.conversation());
        message.setSender(sender);
        message.setMessageType(messageType);
        message.setBody(body);
        message = messageRepository.save(message);

        saveMessageAttachments(message, attachmentIds);
        touchConversation(access.conversation(), message.getSentAt());
        markSenderRead(access.participant(), message.getId());

        return toMessageResponse(message);
    }

    @Override
    @Transactional
    public BroadcastResultResponse broadcast(UUID teacherUserId, BroadcastRequest request) {
        TeacherProfile teacher = teacherService.resolveTeacher(teacherUserId);
        User teacherUser = requireActiveUser(teacher.getUser(), "Teacher");
        BroadcastAudience audience = resolveBroadcastAudience(teacher, request);

        List<UUID> attachmentIds = normalizeAttachmentIds(request.getAttachmentFileIds());
        validateAttachmentIds(UserRole.TEACHER, teacherUserId, attachmentIds);

        String body = blankToNull(request.getBody());
        validateMessagePayload(MessageType.text, body, attachmentIds);

        List<User> participantUsers = new ArrayList<>();
        participantUsers.add(teacherUser);
        participantUsers.addAll(audience.recipients());

        Conversation conversation = createConversation(
                teacher,
                ConversationType.broadcast,
                audience.group(),
                audience.title(),
                teacherUserId,
                participantUsers
        );

        Message message = new Message();
        message.setConversation(conversation);
        message.setSender(teacherUser);
        message.setMessageType(MessageType.text);
        message.setBody(body);
        message = messageRepository.save(message);

        saveMessageAttachments(message, attachmentIds);
        touchConversation(conversation, message.getSentAt());
        markSenderRead(
                conversationParticipantRepository.findByConversationIdAndUserId(conversation.getId(), teacherUserId)
                        .orElse(null),
                message.getId()
        );

        return BroadcastResultResponse.builder()
                .conversationId(conversation.getId().toString())
                .messageId(message.getId().toString())
                .targetType(request.getTargetType().getValue())
                .title(audience.title())
                .recipientCount(audience.recipients().size())
                .sentAt(message.getSentAt())
                .build();
    }

    private ConversationAccess resolveConversationAccess(AuthenticatedPrincipal principal, UUID conversationId) {
        if (principal.role() == UserRole.TEACHER) {
            TeacherProfile teacher = teacherService.resolveTeacher(principal.userId());
            Conversation conversation = conversationRepository.findByIdAndTeacherId(conversationId, teacher.getId())
                    .orElseThrow(() -> ApiException.notFound("Conversation not found"));
            ConversationParticipant participant = conversationParticipantRepository
                    .findByConversationIdAndUserId(conversationId, principal.userId())
                    .orElseThrow(() -> ApiException.notFound("Conversation not found"));
            return new ConversationAccess(conversation, participant);
        }

        ConversationParticipant participant = conversationParticipantRepository
                .findWithConversationByConversationIdAndUserId(conversationId, principal.userId())
                .orElseThrow(() -> ApiException.notFound("Conversation not found"));
        return new ConversationAccess(participant.getConversation(), participant);
    }

    private Conversation resolveConversation(AuthenticatedPrincipal principal, UUID conversationId) {
        return resolveConversationAccess(principal, conversationId).conversation();
    }

    private Optional<Conversation> findDirectConversation(UUID teacherId, ConversationType type, UUID teacherUserId, UUID otherUserId) {
        return conversationRepository.findDirectConversationsByParticipantUserIds(
                teacherId,
                type,
                Set.of(teacherUserId, otherUserId)
        ).stream().findFirst();
    }

    private Conversation createConversation(TeacherProfile teacher, ConversationType type, Group group, String title,
                                            UUID createdByUserId, List<User> participants) {
        Conversation conversation = new Conversation();
        conversation.setTeacher(teacher);
        conversation.setType(type);
        conversation.setGroup(group);
        conversation.setTitle(blankToNull(title));
        conversation.setCreatedByUserId(createdByUserId);
        conversation = conversationRepository.save(conversation);

        Set<UUID> seen = new LinkedHashSet<>();
        List<ConversationParticipant> participantRows = new ArrayList<>();
        for (User participantUser : participants) {
            if (participantUser == null || !seen.add(participantUser.getId())) {
                continue;
            }
            ConversationParticipant participant = new ConversationParticipant();
            participant.setConversation(conversation);
            participant.setUser(participantUser);
            participantRows.add(participant);
        }
        conversationParticipantRepository.saveAll(participantRows);
        conversation.setParticipants(participantRows);
        return conversation;
    }

    private void syncGroupParticipants(Conversation conversation, TeacherProfile teacher) {
        User teacherUser = requireActiveUser(teacher.getUser(), "Teacher");
        Set<UUID> allowedUserIds = new LinkedHashSet<>();
        allowedUserIds.add(teacherUser.getId());

        List<User> usersToEnsure = new ArrayList<>();
        usersToEnsure.add(teacherUser);

        for (GroupStudent membership : groupStudentRepository
                .findActiveMembersByGroupId(conversation.getGroup().getId(), teacher.getId())) {
            User user = membership.getStudent().getUser();
            if (user != null && user.isActive() && allowedUserIds.add(user.getId())) {
                usersToEnsure.add(user);
            }
        }

        List<ConversationParticipant> existing = conversationParticipantRepository
                .findAllWithUserByConversationId(conversation.getId());
        Set<UUID> existingIds = existing.stream()
                .map(cp -> cp.getUser().getId())
                .collect(Collectors.toSet());

        for (User user : usersToEnsure) {
            if (existingIds.contains(user.getId())) {
                continue;
            }
            ConversationParticipant participant = new ConversationParticipant();
            participant.setConversation(conversation);
            participant.setUser(user);
            conversationParticipantRepository.save(participant);
        }

        conversationParticipantRepository.deleteAllByConversationIdAndUserIdNotIn(conversation.getId(), allowedUserIds);

        if (!Objects.equals(conversation.getTitle(), conversation.getGroup().getName())) {
            conversation.setTitle(conversation.getGroup().getName());
            conversationRepository.save(conversation);
        }
    }

    private BroadcastAudience resolveBroadcastAudience(TeacherProfile teacher, BroadcastRequest request) {
        if (request.getTargetType() == null) {
            throw ApiException.badRequest("targetType is required");
        }

        return switch (request.getTargetType()) {
            case ALL_PARENTS -> {
                List<User> recipients = messagingAudienceRepository.findDistinctParentsByTeacherId(teacher.getId())
                        .stream()
                        .map(ParentProfile::getUser)
                        .filter(Objects::nonNull)
                        .filter(User::isActive)
                        .distinct()
                        .toList();
                yield new BroadcastAudience(null, "Broadcast to all parents", requireRecipients(recipients));
            }
            case GROUP_PARENTS -> {
                if (request.getGroupId() == null) {
                    throw ApiException.badRequest("groupId is required for group_parents broadcast");
                }
                Group group = groupRepository.findByIdAndTeacherId(request.getGroupId(), teacher.getId())
                        .orElseThrow(() -> ApiException.notFound("Group not found"));
                Set<UUID> studentIds = groupStudentRepository.findActiveMembersByGroupId(group.getId(), teacher.getId())
                        .stream()
                        .map(gs -> gs.getStudent().getId())
                        .collect(Collectors.toSet());
                List<User> recipients = studentIds.isEmpty()
                        ? List.of()
                        : messagingAudienceRepository.findDistinctParentsByStudentIds(studentIds).stream()
                        .map(ParentProfile::getUser)
                        .filter(Objects::nonNull)
                        .filter(User::isActive)
                        .distinct()
                        .toList();
                yield new BroadcastAudience(group, "Broadcast to parents of " + group.getName(), requireRecipients(recipients));
            }
            case SELECTED_STUDENTS -> {
                Set<UUID> studentIds = normalizeStudentIds(request.getStudentIds());
                if (studentIds.isEmpty()) {
                    throw ApiException.badRequest("studentIds are required for selected_students broadcast");
                }

                List<StudentProfile> students = studentIds.stream()
                        .map(studentId -> studentRepository.findByIdAndTeacherId(studentId, teacher.getId())
                                .orElseThrow(() -> ApiException.notFound("Student not found: " + studentId)))
                        .toList();

                List<String> missingAccounts = students.stream()
                        .filter(student -> student.getUser() == null || !student.getUser().isActive())
                        .map(student -> student.getId().toString())
                        .toList();
                if (!missingAccounts.isEmpty()) {
                    throw ApiException.badRequest(
                            "Selected students must have active linked accounts: " + missingAccounts);
                }

                List<User> recipients = students.stream()
                        .map(StudentProfile::getUser)
                        .distinct()
                        .toList();
                yield new BroadcastAudience(null, "Broadcast to selected students", recipients);
            }
        };
    }

    private List<User> requireRecipients(List<User> recipients) {
        if (recipients == null || recipients.isEmpty()) {
            throw ApiException.badRequest("No active recipients available for this broadcast");
        }
        return recipients;
    }

    private void assertCanSend(UserRole role, ConversationType type) {
        if (role == UserRole.TEACHER) {
            return;
        }
        if (role == UserRole.PARENT && type == ConversationType.direct_teacher_parent) {
            return;
        }
        if (role == UserRole.STUDENT && type == ConversationType.direct_teacher_student) {
            return;
        }
        throw ApiException.forbidden("You cannot send messages in this conversation");
    }

    private void validateMessagePayload(MessageType messageType, String body, List<UUID> attachmentIds) {
        if (messageType == MessageType.system) {
            throw ApiException.badRequest("SYSTEM messages cannot be sent via this endpoint");
        }

        boolean hasBody = body != null;
        boolean hasAttachments = attachmentIds != null && !attachmentIds.isEmpty();
        if (!hasBody && !hasAttachments) {
            throw ApiException.badRequest("Message body or attachments are required");
        }

        if ((messageType == MessageType.image || messageType == MessageType.file) && !hasAttachments) {
            throw ApiException.badRequest("This messageType requires at least one attachment");
        }
    }

    private void validateAttachmentIds(UserRole senderRole, UUID senderUserId, List<UUID> attachmentIds) {
        if (attachmentIds.isEmpty()) {
            return;
        }
        if (senderRole == UserRole.PARENT) {
            throw ApiException.badRequest("Parent message attachments are not supported yet");
        }
        if (senderRole != UserRole.TEACHER && senderRole != UserRole.STUDENT) {
            throw ApiException.forbidden("Access denied");
        }

        long found = uploadedFileRepository.countByIdInAndUploadedByUserIdAndOwnerType(
                attachmentIds,
                senderUserId,
                UploadedFileOwnerType.MESSAGE_ATTACHMENT
        );
        if (found != attachmentIds.size()) {
            throw ApiException.badRequest(
                    "One or more attachment file IDs are invalid, belong to another user, or have the wrong ownerType"
            );
        }
    }

    private void saveMessageAttachments(Message message, List<UUID> attachmentIds) {
        if (attachmentIds.isEmpty()) {
            return;
        }
        List<MessageAttachment> attachments = attachmentIds.stream().map(fileId -> {
            MessageAttachment attachment = new MessageAttachment();
            attachment.setMessage(message);
            attachment.setFileId(fileId);
            return attachment;
        }).toList();
        messageAttachmentRepository.saveAll(attachments);
        message.setAttachments(attachments);
    }

    private void touchConversation(Conversation conversation, Instant updatedAt) {
        conversation.setUpdatedAt(updatedAt != null ? updatedAt : Instant.now());
        conversationRepository.save(conversation);
    }

    private void markSenderRead(ConversationParticipant participant, UUID messageId) {
        if (participant == null) {
            return;
        }
        participant.setLastReadMessageId(messageId);
        conversationParticipantRepository.save(participant);
    }

    private ConversationSummaryResponse toConversationSummary(Conversation conversation, UUID viewerUserId) {
        ConversationParticipant participant = conversationParticipantRepository
                .findByConversationIdAndUserId(conversation.getId(), viewerUserId)
                .orElse(null);
        List<ConversationParticipant> participants = conversationParticipantRepository
                .findAllWithUserByConversationId(conversation.getId());
        Message lastMessage = messageRepository
                .findFirstByConversationIdAndDeletedAtIsNullOrderBySentAtDesc(conversation.getId())
                .orElse(null);

        return ConversationSummaryResponse.builder()
                .id(conversation.getId().toString())
                .type(conversation.getType().toApiValue())
                .title(resolveConversationTitle(conversation, participants, viewerUserId))
                .groupId(conversation.getGroup() != null ? conversation.getGroup().getId().toString() : null)
                .groupName(conversation.getGroup() != null ? conversation.getGroup().getName() : null)
                .updatedAt(conversation.getUpdatedAt())
                .unreadCount(countUnread(conversation.getId(), viewerUserId, participant))
                .lastMessage(lastMessage != null ? toPreviewResponse(lastMessage) : null)
                .build();
    }

    private ConversationDetailResponse toConversationDetail(Conversation conversation, UUID viewerUserId) {
        List<ConversationParticipant> participants = conversationParticipantRepository
                .findAllWithUserByConversationId(conversation.getId());
        return ConversationDetailResponse.builder()
                .id(conversation.getId().toString())
                .type(conversation.getType().toApiValue())
                .title(resolveConversationTitle(conversation, participants, viewerUserId))
                .groupId(conversation.getGroup() != null ? conversation.getGroup().getId().toString() : null)
                .groupName(conversation.getGroup() != null ? conversation.getGroup().getName() : null)
                .createdByUserId(conversation.getCreatedByUserId().toString())
                .createdAt(conversation.getCreatedAt())
                .updatedAt(conversation.getUpdatedAt())
                .participants(participants.stream().map(this::toParticipantResponse).toList())
                .build();
    }

    private ConversationParticipantResponse toParticipantResponse(ConversationParticipant participant) {
        return ConversationParticipantResponse.builder()
                .id(participant.getId().toString())
                .userId(participant.getUser().getId().toString())
                .role(participant.getUser().getRole().name())
                .profileId(resolveProfileId(participant.getUser()))
                .displayName(displayName(participant.getUser()))
                .joinedAt(participant.getJoinedAt())
                .lastReadMessageId(participant.getLastReadMessageId() != null
                        ? participant.getLastReadMessageId().toString() : null)
                .muted(participant.isMuted())
                .build();
    }

    private MessagePreviewResponse toPreviewResponse(Message message) {
        return MessagePreviewResponse.builder()
                .id(message.getId().toString())
                .senderUserId(message.getSender().getId().toString())
                .senderDisplayName(displayName(message.getSender()))
                .messageType(message.getMessageType().toApiValue())
                .bodyPreview(buildPreview(message))
                .sentAt(message.getSentAt())
                .build();
    }

    private MessageResponse toMessageResponse(Message message) {
        return MessageResponse.builder()
                .id(message.getId().toString())
                .conversationId(message.getConversation().getId().toString())
                .senderUserId(message.getSender().getId().toString())
                .senderDisplayName(displayName(message.getSender()))
                .senderRole(message.getSender().getRole().name())
                .messageType(message.getMessageType().toApiValue())
                .body(message.getBody())
                .pinned(message.isPinned())
                .sentAt(message.getSentAt())
                .editedAt(message.getEditedAt())
                .deletedAt(message.getDeletedAt())
                .attachmentFileIds(message.getAttachments().stream()
                        .map(attachment -> attachment.getFileId().toString())
                        .toList())
                .build();
    }

    private long countUnread(UUID conversationId, UUID viewerUserId, ConversationParticipant participant) {
        if (participant == null || participant.getLastReadMessageId() == null) {
            return messageRepository.countByConversationIdAndDeletedAtIsNullAndSenderIdNot(conversationId, viewerUserId);
        }

        Instant lastReadAt = messageRepository.findById(participant.getLastReadMessageId())
                .map(Message::getSentAt)
                .orElse(null);
        if (lastReadAt == null) {
            return messageRepository.countByConversationIdAndDeletedAtIsNullAndSenderIdNot(conversationId, viewerUserId);
        }

        return messageRepository.countByConversationIdAndDeletedAtIsNullAndSentAtAfterAndSenderIdNot(
                conversationId,
                lastReadAt,
                viewerUserId
        );
    }

    private String resolveConversationTitle(Conversation conversation, List<ConversationParticipant> participants, UUID viewerUserId) {
        if (conversation.getTitle() != null && !conversation.getTitle().isBlank()) {
            return conversation.getTitle();
        }

        return switch (conversation.getType()) {
            case group_chat -> conversation.getGroup() != null ? conversation.getGroup().getName() : "Group chat";
            case broadcast -> "Broadcast";
            case direct_teacher_parent, direct_teacher_student -> participants.stream()
                    .map(ConversationParticipant::getUser)
                    .filter(user -> !user.getId().equals(viewerUserId))
                    .findFirst()
                    .map(this::displayName)
                    .orElse("Direct chat");
        };
    }

    private String buildPreview(Message message) {
        if (message.getBody() != null && !message.getBody().isBlank()) {
            String body = message.getBody().trim();
            return body.length() > 120 ? body.substring(0, 120) + "..." : body;
        }
        if (!message.getAttachments().isEmpty()) {
            return message.getMessageType() == MessageType.image ? "[Image]" : "[Attachment]";
        }
        return message.getMessageType() == MessageType.system ? "[System]" : "";
    }

    private String displayName(User user) {
        if (user == null) {
            return "Unknown user";
        }
        return switch (user.getRole()) {
            case TEACHER -> user.getTeacherProfile() != null ? user.getTeacherProfile().getFullName() : user.getPhone();
            case PARENT -> user.getParentProfile() != null ? user.getParentProfile().getFullName() : user.getPhone();
            case STUDENT -> user.getStudentProfile() != null ? user.getStudentProfile().getFullName() : user.getPhone();
            default -> user.getPhone();
        };
    }

    private String resolveProfileId(User user) {
        if (user == null) {
            return null;
        }
        return switch (user.getRole()) {
            case TEACHER -> user.getTeacherProfile() != null ? user.getTeacherProfile().getId().toString() : null;
            case PARENT -> user.getParentProfile() != null ? user.getParentProfile().getId().toString() : null;
            case STUDENT -> user.getStudentProfile() != null ? user.getStudentProfile().getId().toString() : null;
            default -> null;
        };
    }

    private User requireActiveUser(User user, String label) {
        if (user == null) {
            throw ApiException.badRequest(label + " is not linked to an active user account");
        }
        if (!user.isActive()) {
            throw ApiException.badRequest(label + " user account is inactive");
        }
        return user;
    }

    private List<UUID> normalizeAttachmentIds(List<UUID> attachmentFileIds) {
        if (attachmentFileIds == null || attachmentFileIds.isEmpty()) {
            return List.of();
        }
        return new ArrayList<>(new LinkedHashSet<>(attachmentFileIds));
    }

    private Set<UUID> normalizeStudentIds(List<UUID> studentIds) {
        if (studentIds == null || studentIds.isEmpty()) {
            return Set.of();
        }
        return new LinkedHashSet<>(studentIds);
    }

    private int clampSize(int size) {
        int normalized = size <= 0 ? 20 : size;
        return Math.min(normalized, 100);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private record ConversationAccess(Conversation conversation, ConversationParticipant participant) {
    }

    private record BroadcastAudience(Group group, String title, List<User> recipients) {
    }
}
