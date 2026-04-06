package uz.mentr.api.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import uz.mentr.api.auth.entity.LoginAttemptLog;

import java.time.Instant;
import java.util.UUID;

/**
 * Repository for login attempt audit log.
 * Used for rate limiting and security monitoring.
 */
@Repository
public interface LoginAttemptLogRepository extends JpaRepository<LoginAttemptLog, UUID> {

    /** Count failed attempts for a phone number within a time window. */
    @Query("""
        SELECT COUNT(l) FROM LoginAttemptLog l
        WHERE l.phone = :phone
          AND l.success = false
          AND l.attemptedAt >= :since
        """)
    long countFailedAttemptsSince(
            @Param("phone") String phone,
            @Param("since") Instant since
    );

    /** Delete old logs to keep the table from growing indefinitely. */
    @Modifying
    @Query("DELETE FROM LoginAttemptLog l WHERE l.attemptedAt < :cutoff")
    int deleteOlderThan(@Param("cutoff") Instant cutoff);
}
