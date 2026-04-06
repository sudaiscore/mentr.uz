package uz.mentr.api.telegram;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TelegramConnectTokenRepository extends JpaRepository<TelegramConnectToken, UUID> {

    Optional<TelegramConnectToken> findByTokenHash(String tokenHash);

    void deleteByUser_Id(UUID userId);

    void deleteByExpiresAtBefore(Instant instant);
}
