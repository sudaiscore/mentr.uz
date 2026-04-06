package uz.mentr.api.messaging;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Repository
public interface ConversationRepository extends JpaRepository<Conversation, UUID> {

    Optional<Conversation> findByIdAndTeacherId(UUID id, UUID teacherId);

    Page<Conversation> findByTeacherIdOrderByUpdatedAtDescCreatedAtDesc(UUID teacherId, Pageable pageable);

    @Query("""
        SELECT c FROM Conversation c
        JOIN c.participants cp
        WHERE cp.user.id = :userId
        ORDER BY c.updatedAt DESC, c.createdAt DESC
        """)
    Page<Conversation> findVisibleToUser(
            @Param("userId") UUID userId,
            Pageable pageable
    );

    @Query("""
        SELECT c FROM Conversation c
        WHERE c.teacher.id = :teacherId
          AND c.type = :type
          AND (
              SELECT COUNT(cp) FROM ConversationParticipant cp
              WHERE cp.conversation = c
          ) = 2
          AND (
              SELECT COUNT(cp) FROM ConversationParticipant cp
              WHERE cp.conversation = c
                AND cp.user.id IN :userIds
          ) = 2
        ORDER BY c.updatedAt DESC, c.createdAt DESC
        """)
    List<Conversation> findDirectConversationsByParticipantUserIds(
            @Param("teacherId") UUID teacherId,
            @Param("type") ConversationType type,
            @Param("userIds") Set<UUID> userIds
    );

    Optional<Conversation> findByTeacherIdAndTypeAndGroupId(
            UUID teacherId,
            ConversationType type,
            UUID groupId
    );
}
