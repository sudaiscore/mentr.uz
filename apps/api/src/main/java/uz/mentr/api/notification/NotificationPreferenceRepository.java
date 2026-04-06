package uz.mentr.api.notification;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import uz.mentr.api.user.UserRole;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface NotificationPreferenceRepository extends JpaRepository<NotificationPreference, UUID> {

    List<NotificationPreference> findByTeacherIdAndGroupIsNullAndStudentIsNullOrderByTargetRoleAscEventTypeAsc(
            UUID teacherId
    );

    Optional<NotificationPreference> findByTeacherIdAndTargetRoleAndEventTypeAndGroupIsNullAndStudentIsNull(
            UUID teacherId,
            UserRole targetRole,
            NotificationEventType eventType
    );
}
