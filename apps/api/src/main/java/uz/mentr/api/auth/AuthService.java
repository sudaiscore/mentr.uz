package uz.mentr.api.auth;

import uz.mentr.api.auth.dto.*;
import uz.mentr.api.user.User;

import java.util.UUID;

/**
 * Auth service contract.
 */
public interface AuthService {

    /** Authenticate with phone + password. Returns JWT tokens on success. */
    LoginResponse login(LoginRequest request, String ipAddress);

    /** Rotate refresh token: validate old → revoke → issue new pair. */
    LoginResponse refreshToken(RefreshTokenRequest request);

    /** Revoke the given refresh token (logout). */
    void logout(UUID userId, LogoutRequest request);

    /** Return the current authenticated user's profile summary. */
    MeResponse me(UUID userId);

    /** Change password for the authenticated user; revokes all refresh tokens. */
    void changePassword(UUID userId, ChangePasswordRequest request);

    /**
     * Register a new teacher account and immediately issue JWT tokens.
     * Atomically creates: User (role=TEACHER) + TeacherProfile.
     * Returns the same LoginResponse shape as a normal login so the
     * client can skip a second /login call.
     *
     * @throws uz.mentr.api.common.exception.ApiException (409) if phone is already registered
     */
    LoginResponse registerTeacher(RegisterTeacherRequest request);

    // ── Internal helper (used for bootstrapping test/dev users) ──────────

    /** Save a brand-new user. Used only by DevDataSeeder. */
    User createUser(String phone, String rawPassword, uz.mentr.api.user.UserRole role, String fullName);
}

