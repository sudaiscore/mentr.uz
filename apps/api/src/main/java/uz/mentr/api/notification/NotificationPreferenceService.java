package uz.mentr.api.notification;

import uz.mentr.api.notification.dto.NotificationPreferenceResponse;
import uz.mentr.api.notification.dto.UpdateNotificationPreferencesRequest;
import uz.mentr.api.user.UserRole;

import java.util.List;
import java.util.UUID;

public interface NotificationPreferenceService {

    List<NotificationPreferenceResponse> list(UUID teacherUserId);

    List<NotificationPreferenceResponse> update(UUID teacherUserId, UpdateNotificationPreferencesRequest request);

    boolean isInAppEnabled(UUID teacherId, UserRole targetRole, NotificationEventType eventType);

    boolean isTelegramEnabled(UUID teacherId, UserRole targetRole, NotificationEventType eventType);
}
