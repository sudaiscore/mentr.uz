package uz.mentr.api.messaging;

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
import uz.mentr.api.user.profile.TeacherProfile;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(
    name = "conversations",
    indexes = {
        @Index(name = "idx_conversations_teacher_id", columnList = "teacher_id"),
        @Index(name = "idx_conversations_type", columnList = "type"),
        @Index(name = "idx_conversations_group_id", columnList = "group_id")
    }
)
@Getter
@Setter
@NoArgsConstructor
@ToString(exclude = {"teacher", "group", "participants", "messages"})
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = false)
public class Conversation extends BaseEntityWithId {

    @EqualsAndHashCode.Include
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "teacher_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_conversations_teacher"))
    private TeacherProfile teacher;

    @Enumerated(EnumType.STRING)
    @JdbcType(PostgreSQLEnumJdbcType.class)
    @Column(name = "type", nullable = false, columnDefinition = "conversation_type")
    private ConversationType type;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "group_id",
            foreignKey = @ForeignKey(name = "fk_conversations_group"))
    private Group group;

    @Column(name = "title", length = 255)
    private String title;

    @Column(name = "created_by_user_id", nullable = false)
    private UUID createdByUserId;

    @OneToMany(mappedBy = "conversation", cascade = CascadeType.ALL,
            fetch = FetchType.LAZY, orphanRemoval = true)
    private List<ConversationParticipant> participants = new ArrayList<>();

    @OneToMany(mappedBy = "conversation", cascade = CascadeType.ALL,
            fetch = FetchType.LAZY, orphanRemoval = true)
    private List<Message> messages = new ArrayList<>();
}
