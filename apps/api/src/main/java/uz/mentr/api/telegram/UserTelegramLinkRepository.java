package uz.mentr.api.telegram;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserTelegramLinkRepository extends JpaRepository<UserTelegramLink, UUID> {

    Optional<UserTelegramLink> findByUser_Id(UUID userId);

    Optional<UserTelegramLink> findByUser_IdAndIsActiveTrue(UUID userId);

    Optional<UserTelegramLink> findByTelegramUserId(Long telegramUserId);
}
