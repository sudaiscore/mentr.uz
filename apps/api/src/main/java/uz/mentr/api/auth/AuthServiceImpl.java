package uz.mentr.api.auth;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.mentr.api.auth.dto.*;
import uz.mentr.api.auth.entity.LoginAttemptLog;
import uz.mentr.api.auth.entity.RefreshToken;
import uz.mentr.api.common.exception.ApiException;
import uz.mentr.api.user.User;
import uz.mentr.api.user.UserRepository;
import uz.mentr.api.user.UserRole;
import uz.mentr.api.user.profile.TeacherProfile;
import uz.mentr.api.user.profile.ParentProfile;
import uz.mentr.api.user.profile.StudentProfile;

import java.time.Instant;
import java.util.UUID;

/**
 * Full implementation of authentication logic.
 *
 * <ul>
 *   <li>Login: phone → verify BCrypt → issue JWT access + refresh → store hashed refresh token</li>
 *   <li>Refresh: validate refresh token hash → rotate (revoke old, issue new)</li>
 *   <li>Logout: revoke matching refresh token in DB</li>
 *   <li>Me: load user + role-specific profile</li>
 *   <li>Change password: verify current → BCrypt new → revoke all refresh tokens</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final LoginAttemptLogRepository loginAttemptLogRepository;
    private final TokenService tokenService;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.jwt.refresh-token-expiry-ms:604800000}")
    private long refreshTokenExpiryMs;

    // ─── Login ────────────────────────────────────────────────────────────

    @Override
    @Transactional
    public LoginResponse login(LoginRequest request, String ipAddress) {
        String phone = request.getPhone();

        // 1. Find user
        User user = userRepository.findByPhone(phone)
                .orElseThrow(() -> {
                    logAttempt(phone, false, ipAddress);
                    return ApiException.unauthorized("Invalid phone or password");
                });

        // 2. Check active
        if (!user.isActive()) {
            logAttempt(phone, false, ipAddress);
            throw ApiException.unauthorized("Account is deactivated");
        }

        // 3. Verify password
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            logAttempt(phone, false, ipAddress);
            throw ApiException.unauthorized("Invalid phone or password");
        }

        // 4. Generate tokens
        String rawRefreshToken = tokenService.generateRefreshToken();
        String accessToken = tokenService.generateAccessToken(user);

        // 5. Persist refresh token hash
        persistRefreshToken(user, rawRefreshToken);

        // 6. Log success
        logAttempt(phone, true, ipAddress);
        log.info("User {} logged in (role={})", user.getId(), user.getRole());

        // 7. Build and return response
        return buildLoginResponse(user, accessToken, rawRefreshToken);
    }

    // ─── Refresh Token Rotation ────────────────────────────────────────────

    @Override
    @Transactional
    public LoginResponse refreshToken(RefreshTokenRequest request) {
        String tokenHash = tokenService.hashRefreshToken(request.getRefreshToken());

        // Find active token by hash
        RefreshToken stored = refreshTokenRepository
                .findActiveByTokenHash(tokenHash, Instant.now())
                .orElseThrow(() -> ApiException.unauthorized("Refresh token is invalid or expired"));

        User user = stored.getUser();

        // Revoke old token (rotation)
        stored.revoke();
        refreshTokenRepository.save(stored);

        // Issue new pair
        String newRawRefreshToken = tokenService.generateRefreshToken();
        String newAccessToken = tokenService.generateAccessToken(user);

        persistRefreshToken(user, newRawRefreshToken);

        log.debug("Refresh token rotated for user {}", user.getId());
        return buildLoginResponse(user, newAccessToken, newRawRefreshToken);
    }

    // ─── Logout ────────────────────────────────────────────────────────────

    @Override
    @Transactional
    public void logout(UUID userId, LogoutRequest request) {
        String tokenHash = tokenService.hashRefreshToken(request.getRefreshToken());

        refreshTokenRepository
                .findActiveByTokenHash(tokenHash, Instant.now())
                .filter(rt -> rt.getUser().getId().equals(userId))
                .ifPresentOrElse(
                        rt -> {
                            rt.revoke();
                            refreshTokenRepository.save(rt);
                            log.info("User {} logged out, token revoked", userId);
                        },
                        () -> log.warn("Logout: no active token found for user {}", userId)
                );
    }

    // ─── Me ────────────────────────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public MeResponse me(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("User not found"));

        MeResponse.ProfileSummary profile = buildProfileSummary(user);

        return MeResponse.builder()
                .id(user.getId().toString())
                .phone(user.getPhone())
                .role(user.getRole().name())
                .active(user.isActive())
                .profile(profile)
                .build();
    }

    // ─── Change Password ───────────────────────────────────────────────────

    @Override
    @Transactional
    public void changePassword(UUID userId, ChangePasswordRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("User not found"));

        // Verify current password
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            throw ApiException.badRequest("Current password is incorrect");
        }

        // Update password
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        // Revoke all refresh tokens (security: force re-login everywhere)
        int revoked = refreshTokenRepository.revokeAllForUser(userId, Instant.now());
        log.info("Password changed for user {}; {} refresh tokens revoked", userId, revoked);
    }

    // ─── Register Teacher (public) ─────────────────────────────────────────

    /**
     * Atomically registers a new teacher and immediately issues JWT tokens.
     *
     * <p><strong>Transaction boundary:</strong> User and TeacherProfile are saved
     * within the same @Transactional method. If TeacherProfile creation throws,
     * the User row is rolled back — no orphaned rows.
     *
     * <p><strong>Immediate-login choice:</strong> returning LoginResponse avoids
     * a redundant /login call from the client. The token issuance path is identical
     * to normal login (same helpers: persistRefreshToken + buildLoginResponse).
     *
     * @throws ApiException HTTP 409 if phone is already registered.
     */
    @Override
    @Transactional
    public LoginResponse registerTeacher(RegisterTeacherRequest request) {
        String phone = request.getPhone().trim();

        // 1. Duplicate phone guard
        if (userRepository.existsByPhone(phone)) {
            throw ApiException.conflict("Phone number is already registered");
        }

        // 2. Create User (role=TEACHER, active by default)
        User user = new User();
        user.setPhone(phone);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setRole(UserRole.TEACHER);
        user.setActive(true);
        user = userRepository.save(user);

        // 3. Create TeacherProfile linked to the user (same transaction)
        TeacherProfile profile = new TeacherProfile();
        profile.setUser(user);
        profile.setFullName(request.getFullName().trim());
        user.setTeacherProfile(profile);
        userRepository.save(user);

        // 4. Issue tokens (same path as login)
        String rawRefreshToken = tokenService.generateRefreshToken();
        String accessToken     = tokenService.generateAccessToken(user);
        persistRefreshToken(user, rawRefreshToken);

        log.info("Teacher registered: userId={}, phone={}", user.getId(), phone);

        return buildLoginResponse(user, accessToken, rawRefreshToken);
    }


    @Override
    @Transactional
    public User createUser(String phone, String rawPassword, UserRole role, String fullName) {
        if (userRepository.existsByPhone(phone)) {
            return userRepository.findByPhone(phone).orElseThrow();
        }

        User user = new User();
        user.setPhone(phone);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setRole(role);
        user.setActive(true);
        user = userRepository.save(user);

        if (role == UserRole.TEACHER) {
            TeacherProfile profile = new TeacherProfile();
            profile.setUser(user);
            profile.setFullName(fullName);
            user.setTeacherProfile(profile);
            userRepository.save(user);
        } else if (role == UserRole.PARENT) {
            ParentProfile profile = new ParentProfile();
            profile.setUser(user);
            profile.setFullName(fullName);
            user.setParentProfile(profile);
            userRepository.save(user);
        } else if (role == UserRole.STUDENT) {
            StudentProfile profile = new StudentProfile();
            profile.setUser(user);
            String[] studentNameParts = splitFullName(fullName);
            profile.setFirstName(studentNameParts[0]);
            profile.setLastName(studentNameParts[1]);
            user.setStudentProfile(profile);
            userRepository.save(user);
        }

        log.info("Created {} user: phone={}", role, phone);
        return user;
    }

    // ─── Private helpers ───────────────────────────────────────────────────

    private void persistRefreshToken(User user, String rawToken) {
        RefreshToken rt = new RefreshToken();
        rt.setUser(user);
        rt.setTokenHash(tokenService.hashRefreshToken(rawToken));
        rt.setExpiresAt(Instant.now().plusMillis(refreshTokenExpiryMs));
        refreshTokenRepository.save(rt);
    }

    private void logAttempt(String phone, boolean success, String ipAddress) {
        try {
            loginAttemptLogRepository.save(LoginAttemptLog.of(phone, success, ipAddress));
        } catch (Exception e) {
            log.warn("Failed to persist login attempt log: {}", e.getMessage());
        }
    }

    private String[] splitFullName(String fullName) {
        String normalized = fullName == null ? "" : fullName.trim().replaceAll("\\s+", " ");
        if (normalized.isEmpty()) {
            return new String[]{"Student", "User"};
        }

        int separatorIndex = normalized.indexOf(' ');
        if (separatorIndex < 0) {
            return new String[]{normalized, normalized};
        }

        return new String[]{
                normalized.substring(0, separatorIndex),
                normalized.substring(separatorIndex + 1)
        };
    }

    private MeResponse.ProfileSummary buildProfileSummary(User user) {
        return switch (user.getRole()) {
            case TEACHER -> {
                TeacherProfile p = user.getTeacherProfile();
                yield p != null
                        ? MeResponse.ProfileSummary.builder()
                                .profileId(p.getId().toString())
                                .fullName(p.getFullName())
                                .build()
                        : null;
            }
            case PARENT -> {
                ParentProfile p = user.getParentProfile();
                yield p != null
                        ? MeResponse.ProfileSummary.builder()
                                .profileId(p.getId().toString())
                                .fullName(p.getFullName())
                                .build()
                        : null;
            }
            case STUDENT -> {
                StudentProfile p = user.getStudentProfile();
                yield p != null
                        ? MeResponse.ProfileSummary.builder()
                                .profileId(p.getId().toString())
                                .fullName(p.getFullName())
                                .build()
                        : null;
            }
            case SUPER_ADMIN -> null;
        };
    }

    private LoginResponse buildLoginResponse(User user, String accessToken, String rawRefreshToken) {
        String redirectTo = switch (user.getRole()) {
            case TEACHER    -> "/app/dashboard";
            case PARENT     -> "/parent/dashboard";
            case STUDENT    -> "/student/dashboard";
            case SUPER_ADMIN -> "/admin/dashboard";
        };

        return LoginResponse.builder()
                .accessToken(accessToken)
                .refreshToken(rawRefreshToken)
                .expiresIn(tokenService.accessTokenExpirySeconds())
                .user(LoginResponse.UserSummary.builder()
                        .id(user.getId().toString())
                        .phone(user.getPhone())
                        .role(user.getRole().name())
                        .build())
                .redirectTo(redirectTo)
                .build();
    }
}
