package uz.mentr.api.notification;

import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.JdbcType;
import org.hibernate.dialect.PostgreSQLEnumJdbcType;
import uz.mentr.api.common.entity.BaseEntityWithId;
import uz.mentr.api.group.Group;
import uz.mentr.api.user.UserRole;
import uz.mentr.api.user.profile.StudentProfile;
import uz.mentr.api.user.profile.TeacherProfile;

@Entity
@Table(
    name = "notification_preferences",
    indexes = {
        @Index(name = "idx_notification_preferences_teacher_id", columnList = "teacher_id"),
        @Index(name = "idx_notification_preferences_target_role", columnList = "target_role"),
        @Index(name = "idx_notification_preferences_event_type", columnList = "event_type")
    }
)
@Getter
@Setter
@NoArgsConstructor
@ToString(exclude = {"teacher", "group", "student"})
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = false)
public class NotificationPreference extends BaseEntityWithId {

    @EqualsAndHashCode.Include
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "teacher_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_notification_preferences_teacher"))
    private TeacherProfile teacher;

    @Enumerated(EnumType.STRING)
    @JdbcType(PostgreSQLEnumJdbcType.class)
    @Column(name = "target_role", nullable = false, columnDefinition = "user_role")
    private UserRole targetRole;

    @Enumerated(EnumType.STRING)
    @JdbcType(PostgreSQLEnumJdbcType.class)
    @Column(name = "event_type", nullable = false, columnDefinition = "notification_event_type")
    private NotificationEventType eventType;

    @Column(name = "via_in_app", nullable = false)
    private boolean viaInApp = true;

    @Column(name = "via_telegram", nullable = false)
    private boolean viaTelegram;

    @Column(name = "is_enabled", nullable = false)
    private boolean isEnabled = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "group_id", foreignKey = @ForeignKey(name = "fk_notification_preferences_group"))
    private Group group;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", foreignKey = @ForeignKey(name = "fk_notification_preferences_student"))
    private StudentProfile student;
}
