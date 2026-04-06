package uz.mentr.api.messaging;

import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.JdbcType;
import org.hibernate.dialect.PostgreSQLEnumJdbcType;
import uz.mentr.api.user.User;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(
    name = "messages",
    indexes = {
        @Index(name = "idx_messages_sender_user_id", columnList = "sender_user_id")
    }
)
@Getter
@Setter
@NoArgsConstructor
@ToString(exclude = {"conversation", "sender", "attachments"})
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = false)
public class Message {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false, columnDefinition = "UUID")
    private UUID id;

    @EqualsAndHashCode.Include
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "conversation_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_messages_conversation"))
    private Conversation conversation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sender_user_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_messages_sender_user"))
    private User sender;

    @Enumerated(EnumType.STRING)
    @JdbcType(PostgreSQLEnumJdbcType.class)
    @Column(name = "message_type", nullable = false, columnDefinition = "message_type")
    private MessageType messageType = MessageType.text;

    @Column(name = "body")
    private String body;

    @Column(name = "is_pinned", nullable = false)
    private boolean isPinned = false;

    @Column(name = "sent_at", nullable = false, columnDefinition = "TIMESTAMPTZ")
    private Instant sentAt;

    @Column(name = "edited_at", columnDefinition = "TIMESTAMPTZ")
    private Instant editedAt;

    @Column(name = "deleted_at", columnDefinition = "TIMESTAMPTZ")
    private Instant deletedAt;

    @OneToMany(mappedBy = "message", cascade = CascadeType.ALL,
            fetch = FetchType.LAZY, orphanRemoval = true)
    private List<MessageAttachment> attachments = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        if (sentAt == null) {
            sentAt = Instant.now();
        }
    }
}
