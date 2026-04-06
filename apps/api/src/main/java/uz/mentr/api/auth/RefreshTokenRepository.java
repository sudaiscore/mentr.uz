package uz.mentr.api.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import uz.mentr.api.auth.entity.RefreshToken;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository for {@link RefreshToken}.
 * Used by the auth layer to issue, validate, and revoke tokens.
 */
@Repository
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {

    /** Look up an active (non-expired, non-revoked) token by hash. */
    @Query("""
        SELECT rt FROM RefreshToken rt
        WHERE rt.tokenHash = :hash
          AND rt.revokedAt IS NULL
          AND rt.expiresAt > :now
        """)
    Optional<RefreshToken> findActiveByTokenHash(
            @Param("hash") String tokenHash,
            @Param("now") Instant now
    );

    /** Revoke all tokens for a user (on logout-all-devices or password change). */
    @Modifying
    @Query("""
        UPDATE RefreshToken rt
        SET rt.revokedAt = :now
        WHERE rt.user.id = :userId AND rt.revokedAt IS NULL
        """)
    int revokeAllForUser(@Param("userId") UUID userId, @Param("now") Instant now);

    /** Delete expired and revoked tokens — called by a scheduled cleanup job. */
    @Modifying
    @Query("""
        DELETE FROM RefreshToken rt
        WHERE rt.expiresAt < :cutoff OR rt.revokedAt IS NOT NULL
        """)
    int deleteExpiredAndRevoked(@Param("cutoff") Instant cutoff);
}
