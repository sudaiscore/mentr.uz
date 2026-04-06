package uz.mentr.api.auth.entity;

import jakarta.persistence.*;
import lombok.*;
import uz.mentr.api.common.entity.BaseEntityWithId;

import java.time.Instant;

/**
 * Append-only audit log of login attempts.
 * <p>
 * Used for:
 * - Rate limiting (count failed attempts per phone in last N minutes)
 * - Security alerting
 * - Fraud detection
 * <p>
 * No FK to users — we log even attempts with unknown phone numbers.
 */
@Entity
@Table(name = "login_attempt_logs")
@Getter
@Setter
@NoArgsConstructor
@ToString
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = false)
public class LoginAttemptLog extends BaseEntityWithId {

    @EqualsAndHashCode.Include
    @Column(name = "phone", nullable = false, length = 20)
    private String phone;

    @Column(name = "success", nullable = false)
    private boolean success;

    /** IPv4 or IPv6 address of the request originator. */
    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(name = "attempted_at", nullable = false, columnDefinition = "TIMESTAMPTZ")
    private Instant attemptedAt;

    @PrePersist
    protected void onCreate() {
        // Override: this entity only uses attempted_at, not createdAt/updatedAt
        // Still call super to keep createdAt populated at the entity level
        super.onCreate();
        if (this.attemptedAt == null) {
            this.attemptedAt = Instant.now();
        }
    }

    // ─── Factory ──────────────────────────────────────────────────────────

    public static LoginAttemptLog of(String phone, boolean success, String ipAddress) {
        LoginAttemptLog log = new LoginAttemptLog();
        log.phone = phone;
        log.success = success;
        log.ipAddress = ipAddress;
        log.attemptedAt = Instant.now();
        return log;
    }
}
