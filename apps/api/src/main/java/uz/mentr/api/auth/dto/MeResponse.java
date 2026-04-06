package uz.mentr.api.auth.dto;

import lombok.Builder;
import lombok.Data;

/**
 * Response for GET /api/v1/auth/me.
 * Returns the authenticated user's identity and role-specific profile summary.
 */
@Data
@Builder
public class MeResponse {

    private String id;
    private String phone;
    private String role;
    private boolean active;

    /**
     * Role-specific profile summary.
     * Null for SUPER_ADMIN (no separate profile table).
     */
    private ProfileSummary profile;

    @Data
    @Builder
    public static class ProfileSummary {
        /** The profile table PK (also the tenant ID for teachers). */
        private String profileId;
        private String fullName;
    }
}
