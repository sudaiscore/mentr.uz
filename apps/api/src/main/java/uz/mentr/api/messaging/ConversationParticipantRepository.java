package uz.mentr.api.messaging;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ConversationParticipantRepository extends JpaRepository<ConversationParticipant, UUID> {

    Optional<ConversationParticipant> findByConversationIdAndUserId(UUID conversationId, UUID userId);

    @Query("""
        SELECT cp FROM ConversationParticipant cp
        JOIN FETCH cp.conversation c
        LEFT JOIN FETCH c.group
        WHERE c.id = :conversationId
          AND cp.user.id = :userId
        """)
    Optional<ConversationParticipant> findWithConversationByConversationIdAndUserId(
            @Param("conversationId") UUID conversationId,
            @Param("userId") UUID userId
    );

    @Query("""
        SELECT cp FROM ConversationParticipant cp
        JOIN FETCH cp.user
        WHERE cp.conversation.id = :conversationId
        ORDER BY cp.joinedAt ASC
        """)
    List<ConversationParticipant> findAllWithUserByConversationId(@Param("conversationId") UUID conversationId);

    @Modifying
    @Query("""
        DELETE FROM ConversationParticipant cp
        WHERE cp.conversation.id = :conversationId
          AND cp.user.id NOT IN :userIds
        """)
    int deleteAllByConversationIdAndUserIdNotIn(
            @Param("conversationId") UUID conversationId,
            @Param("userIds") Collection<UUID> userIds
    );
}
