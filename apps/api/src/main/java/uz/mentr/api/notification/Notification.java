package uz.mentr.api.notification;

import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.JdbcType;
import org.hibernate.dialect.PostgreSQLEnumJdbcType;
import uz.mentr.api.user.User;
import uz.mentr.api.user.profile.TeacherProfile;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
    name = "notifications",
    indexes = {
        @Index(name = "idx_notifications_user_id", columnList = "user_id"),
        @Index(name = "idx_notifications_teacher_id", columnList = "teacher_id"),
        @Index(name = "idx_notifications_event_type", columnList = "event_type"),
        @Index(name = "idx_notifications_user_read_created_at", columnList = "user_id, is_read, created_at")
    }
)
@Getter
@Setter
@NoArgsConstructor
@ToString(exclude = {"teacher", "user"})
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false, columnDefinition = "UUID")
    @EqualsAndHashCode.Include
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "teacher_id", foreignKey = @ForeignKey(name = "fk_notifications_teacher"))
    private TeacherProfile teacher;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, foreignKey = @ForeignKey(name = "fk_notifications_user"))
    private User user;

    @Enumerated(EnumType.STRING)
    @JdbcType(PostgreSQLEnumJdbcType.class)
    @Column(name = "event_type", nullable = false, columnDefinition = "notification_event_type")
    private NotificationEventType eventType;

    @Column(name = "title", nullable = false, length = 255)
    private String title;

    @Column(name = "body", nullable = false, columnDefinition = "TEXT")
    private String body;

    @Column(name = "related_entity_type", length = 50)
    private String relatedEntityType;

    @Column(name = "related_entity_id", columnDefinition = "UUID")
    private UUID relatedEntityId;

    @Enumerated(EnumType.STRING)
    @JdbcType(PostgreSQLEnumJdbcType.class)
    @Column(name = "channel", nullable = false, columnDefinition = "notification_channel")
    private NotificationChannel channel = NotificationChannel.in_app;

    @Column(name = "is_read", nullable = false)
    private boolean isRead;

    @Column(name = "read_at", columnDefinition = "TIMESTAMPTZ")
    private Instant readAt;

    @Column(name = "scheduled_for", columnDefinition = "TIMESTAMPTZ")
    private Instant scheduledFor;

    @Column(name = "sent_at", columnDefinition = "TIMESTAMPTZ")
    private Instant sentAt;

    @Column(name = "created_at", nullable = false, updatable = false, columnDefinition = "TIMESTAMPTZ")
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }
}
