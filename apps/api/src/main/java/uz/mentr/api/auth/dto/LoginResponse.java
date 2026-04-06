package uz.mentr.api.auth.dto;

import lombok.Builder;
import lombok.Data;

/**
 * Response returned from /login and /refresh endpoints.
 */
@Data
@Builder
public class LoginResponse {

    private String accessToken;
    private String refreshToken;
    private long expiresIn;         // access token TTL in seconds

    /** A tiny summary of the authenticated user embedded in the login response. */
    private UserSummary user;

    /**
     * Frontend redirect hint based on role.
     * teacher → /app/dashboard | parent → /parent/dashboard
     * student → /student/dashboard | super_admin → /admin/dashboard
     */
    private String redirectTo;

    @Data
    @Builder
    public static class UserSummary {
        private String id;
        private String phone;
        private String role;
    }
}
