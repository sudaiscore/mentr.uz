package uz.mentr.api.messaging;

import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
    name = "message_attachments",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_message_attachments_message_file",
        columnNames = {"message_id", "file_id"}
    ),
    indexes = {
        @Index(name = "idx_message_attachments_message_id", columnList = "message_id"),
        @Index(name = "idx_message_attachments_file_id", columnList = "file_id")
    }
)
@Getter
@Setter
@NoArgsConstructor
@ToString(exclude = "message")
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = false)
public class MessageAttachment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false, columnDefinition = "UUID")
    private UUID id;

    @EqualsAndHashCode.Include
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "message_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_message_attachments_message"))
    private Message message;

    @Column(name = "file_id", nullable = false, columnDefinition = "UUID")
    private UUID fileId;

    @Column(name = "created_at", nullable = false, updatable = false, columnDefinition = "TIMESTAMPTZ")
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }
}
