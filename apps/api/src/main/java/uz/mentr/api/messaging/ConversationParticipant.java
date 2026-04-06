package uz.mentr.api.messaging;

import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import uz.mentr.api.user.User;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
    name = "conversation_participants",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_conversation_participants_conversation_user",
        columnNames = {"conversation_id", "user_id"}
    ),
    indexes = {
        @Index(name = "idx_conversation_participants_conversation_id", columnList = "conversation_id"),
        @Index(name = "idx_conversation_participants_user_id", columnList = "user_id")
    }
)
@Getter
@Setter
@NoArgsConstructor
@ToString(exclude = {"conversation", "user"})
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = false)
public class ConversationParticipant {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false, columnDefinition = "UUID")
    private UUID id;

    @EqualsAndHashCode.Include
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "conversation_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_conversation_participants_conversation"))
    private Conversation conversation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_conversation_participants_user"))
    private User user;

    @Column(name = "joined_at", nullable = false, columnDefinition = "TIMESTAMPTZ")
    private Instant joinedAt;

    @Column(name = "last_read_message_id", columnDefinition = "UUID")
    private UUID lastReadMessageId;

    @Column(name = "is_muted", nullable = false)
    private boolean isMuted = false;

    @Column(name = "created_at", nullable = false, updatable = false, columnDefinition = "TIMESTAMPTZ")
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        if (joinedAt == null) {
            joinedAt = now;
        }
        if (createdAt == null) {
            createdAt = now;
        }
    }
}
