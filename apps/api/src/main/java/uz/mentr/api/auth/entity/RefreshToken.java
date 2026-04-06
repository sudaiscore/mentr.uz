package uz.mentr.api.auth.entity;

import jakarta.persistence.*;
import lombok.*;
import uz.mentr.api.common.entity.BaseEntityWithId;
import uz.mentr.api.user.User;

import java.time.Instant;

/**
 * Persisted refresh token — enables multi-device login and proper revocation.
 * <p>
 * The raw token is NEVER stored. Only a bcrypt hash ({@code token_hash})
 * is persisted. On refresh, hash the incoming token and compare.
 * <p>
 * Cleanup strategy: a scheduled job (future) should delete rows where
 * {@code expires_at < NOW()} or {@code revoked_at IS NOT NULL}.
 */
@Entity
@Table(name = "refresh_tokens")
@Getter
@Setter
@NoArgsConstructor
@ToString(exclude = {"user", "tokenHash"})
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = false)
public class RefreshToken extends BaseEntityWithId {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false,
                foreignKey = @ForeignKey(name = "fk_refresh_tokens_user"))
    private User user;

    /** Bcrypt hash of the raw refresh token — never the raw value. */
    @EqualsAndHashCode.Include
    @Column(name = "token_hash", nullable = false)
    private String tokenHash;

    @Column(name = "expires_at", nullable = false, columnDefinition = "TIMESTAMPTZ")
    private Instant expiresAt;

    /** Null means active; non-null means this token was revoked and must be rejected. */
    @Column(name = "revoked_at", columnDefinition = "TIMESTAMPTZ")
    private Instant revokedAt;

    // ─── Helpers ──────────────────────────────────────────────────────────

    public boolean isExpired() {
        return Instant.now().isAfter(expiresAt);
    }

    public boolean isRevoked() {
        return revokedAt != null;
    }

    public boolean isValid() {
        return !isExpired() && !isRevoked();
    }

    public void revoke() {
        this.revokedAt = Instant.now();
    }
}
