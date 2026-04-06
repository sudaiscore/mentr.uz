package uz.mentr.api.notification;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.mentr.api.common.exception.ApiException;
import uz.mentr.api.notification.dto.NotificationPreferenceResponse;
import uz.mentr.api.notification.dto.NotificationPreferenceUpdateItemRequest;
import uz.mentr.api.notification.dto.UpdateNotificationPreferencesRequest;
import uz.mentr.api.teacher.TeacherServiceImpl;
import uz.mentr.api.user.UserRole;
import uz.mentr.api.user.profile.TeacherProfile;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class NotificationPreferenceServiceImpl implements NotificationPreferenceService {

    private static final List<UserRole> SUPPORTED_TARGET_ROLES = List.of(UserRole.PARENT, UserRole.STUDENT);

    private final NotificationPreferenceRepository notificationPreferenceRepository;
    private final TeacherServiceImpl teacherService;

    @Override
    @Transactional
    public List<NotificationPreferenceResponse> list(UUID teacherUserId) {
        TeacherProfile teacher = teacherService.resolveTeacher(teacherUserId);
        ensureDefaultPreferences(teacher);
        return fetchGlobalPreferences(teacher.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public List<NotificationPreferenceResponse> update(UUID teacherUserId, UpdateNotificationPreferencesRequest request) {
        TeacherProfile teacher = teacherService.resolveTeacher(teacherUserId);
        Map<PreferenceKey, NotificationPreference> preferencesByKey = ensureDefaultPreferences(teacher);

        for (NotificationPreferenceUpdateItemRequest item : request.getPreferences()) {
            validateUpdateItem(item);

            PreferenceKey key = new PreferenceKey(item.getTargetRole(), item.getEventType());
            NotificationPreference preference = preferencesByKey.get(key);
            if (preference == null) {
                throw ApiException.badRequest("Notification preference not found for targetRole="
                        + item.getTargetRole() + " eventType=" + item.getEventType());
            }

            if (item.getViaInApp() != null) {
                preference.setViaInApp(item.getViaInApp());
            }
            if (item.getViaTelegram() != null) {
                preference.setViaTelegram(item.getViaTelegram());
            }
            if (item.getIsEnabled() != null) {
                preference.setEnabled(item.getIsEnabled());
            }
        }

        notificationPreferenceRepository.saveAll(new ArrayList<>(preferencesByKey.values()));
        return fetchGlobalPreferences(teacher.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isInAppEnabled(UUID teacherId, UserRole targetRole, NotificationEventType eventType) {
        validateTargetRole(targetRole);
        return notificationPreferenceRepository
                .findByTeacherIdAndTargetRoleAndEventTypeAndGroupIsNullAndStudentIsNull(teacherId, targetRole, eventType)
                .map(preference -> preference.isEnabled() && preference.isViaInApp())
                .orElse(true);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isTelegramEnabled(UUID teacherId, UserRole targetRole, NotificationEventType eventType) {
        validateTargetRole(targetRole);
        return notificationPreferenceRepository
                .findByTeacherIdAndTargetRoleAndEventTypeAndGroupIsNullAndStudentIsNull(teacherId, targetRole, eventType)
                .map(preference -> preference.isEnabled() && preference.isViaTelegram())
                .orElse(false);
    }

    private void validateUpdateItem(NotificationPreferenceUpdateItemRequest item) {
        validateTargetRole(item.getTargetRole());

        if (item.getGroupId() != null || item.getStudentId() != null) {
            throw ApiException.badRequest("Scoped notification preferences are not supported in this MVP");
        }
    }

    private void validateTargetRole(UserRole targetRole) {
        if (!SUPPORTED_TARGET_ROLES.contains(targetRole)) {
            throw ApiException.badRequest("Only PARENT and STUDENT notification preferences are supported");
        }
    }

    private Map<PreferenceKey, NotificationPreference> ensureDefaultPreferences(TeacherProfile teacher) {
        List<NotificationPreference> existing = fetchGlobalPreferences(teacher.getId());
        Map<PreferenceKey, NotificationPreference> preferencesByKey = new LinkedHashMap<>();
        for (NotificationPreference preference : existing) {
            preferencesByKey.put(new PreferenceKey(preference.getTargetRole(), preference.getEventType()), preference);
        }

        List<NotificationPreference> missing = new ArrayList<>();
        for (UserRole targetRole : SUPPORTED_TARGET_ROLES) {
            for (NotificationEventType eventType : NotificationEventType.values()) {
                PreferenceKey key = new PreferenceKey(targetRole, eventType);
                if (preferencesByKey.containsKey(key)) {
                    continue;
                }

                NotificationPreference preference = new NotificationPreference();
                preference.setTeacher(teacher);
                preference.setTargetRole(targetRole);
                preference.setEventType(eventType);
                preference.setViaInApp(true);
                preference.setViaTelegram(false);
                preference.setEnabled(true);
                missing.add(preference);
                preferencesByKey.put(key, preference);
            }
        }

        if (!missing.isEmpty()) {
            notificationPreferenceRepository.saveAll(missing);
        }

        return preferencesByKey;
    }

    private List<NotificationPreference> fetchGlobalPreferences(UUID teacherId) {
        return notificationPreferenceRepository
                .findByTeacherIdAndGroupIsNullAndStudentIsNullOrderByTargetRoleAscEventTypeAsc(teacherId);
    }

    private NotificationPreferenceResponse toResponse(NotificationPreference preference) {
        return NotificationPreferenceResponse.builder()
                .id(preference.getId().toString())
                .targetRole(preference.getTargetRole().name())
                .eventType(preference.getEventType().name())
                .viaInApp(preference.isViaInApp())
                .viaTelegram(preference.isViaTelegram())
                .enabled(preference.isEnabled())
                .groupId(preference.getGroup() != null ? preference.getGroup().getId().toString() : null)
                .studentId(preference.getStudent() != null ? preference.getStudent().getId().toString() : null)
                .createdAt(preference.getCreatedAt())
                .updatedAt(preference.getUpdatedAt())
                .build();
    }

    private record PreferenceKey(UserRole targetRole, NotificationEventType eventType) {
    }
}
