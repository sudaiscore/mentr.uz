package uz.mentr.api.auth;

import uz.mentr.api.user.UserRole;

import java.util.UUID;

/**
 * Custom authentication principal stored in the Spring SecurityContext.
 * <p>
 * Populated by {@code JwtAuthenticationFilter} from JWT claims — no DB lookup per request.
 * Injected into controllers via {@code @AuthenticationPrincipal}.
 *
 * @param userId user UUID (JWT subject)
 * @param phone  user phone number (JWT claim)
 * @param role   user role (JWT claim)
 */
public record AuthenticatedPrincipal(UUID userId, String phone, UserRole role) {
}
