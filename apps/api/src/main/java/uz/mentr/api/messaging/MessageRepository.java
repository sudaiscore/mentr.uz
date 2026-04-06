package uz.mentr.api.messaging;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MessageRepository extends JpaRepository<Message, UUID> {

    Page<Message> findByConversationIdAndDeletedAtIsNullOrderBySentAtDesc(UUID conversationId, Pageable pageable);

    Optional<Message> findFirstByConversationIdAndDeletedAtIsNullOrderBySentAtDesc(UUID conversationId);

    long countByConversationIdAndDeletedAtIsNullAndSenderIdNot(UUID conversationId, UUID senderUserId);

    long countByConversationIdAndDeletedAtIsNullAndSentAtAfterAndSenderIdNot(
            UUID conversationId,
            Instant sentAt,
            UUID senderUserId
    );
}
