package uz.mentr.api.auth;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import uz.mentr.api.common.util.JwtUtil;
import uz.mentr.api.user.User;
import uz.mentr.api.user.UserRole;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;

/**
 * Handles all token operations:
 * <ul>
 *   <li>JWT access token generation</li>
 *   <li>Refresh token generation (random, high-entropy)</li>
 *   <li>Refresh token hashing (SHA-256 — appropriate for high-entropy random tokens)</li>
 *   <li>JWT claim extraction for the authentication filter</li>
 * </ul>
 *
 * <p>JWT uses BCrypt for <em>passwords</em>; SHA-256 is used for <em>refresh tokens</em>
 * because they are high-entropy random strings — BCrypt's deliberate slowness
 * would add unnecessary latency to the refresh endpoint.</p>
 */
@Service
@RequiredArgsConstructor
public class TokenService {

    private final JwtUtil jwtUtil;
    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${app.jwt.access-token-expiry-ms:900000}")
    private long accessTokenExpiryMs;

    // ─── Access Token ──────────────────────────────────────────────────────

    /**
     * Generate a signed JWT access token for a user.
     * Claims: sub=userId, role, phone.
     */
    public String generateAccessToken(User user) {
        Map<String, Object> claims = Map.of(
                "role", user.getRole().name(),
                "phone", user.getPhone()
        );
        return jwtUtil.generateAccessToken(user.getId().toString(), claims);
    }

    /** Returns the access token TTL in seconds (for expiresIn field). */
    public long accessTokenExpirySeconds() {
        return accessTokenExpiryMs / 1000;
    }

    // ─── Refresh Token ─────────────────────────────────────────────────────

    /**
     * Generate a cryptographically random, URL-safe refresh token string.
     * This raw value is sent to the client and NEVER stored in the database.
     */
    public String generateRefreshToken() {
        byte[] bytes = new byte[48];      // 384 bits → 64-char base64url string
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /**
     * Hash a raw refresh token using SHA-256 for database storage.
     * The hash is stored; the raw token is only ever given to the client.
     */
    public String hashRefreshToken(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    // ─── JWT Claim Extraction (for JwtAuthenticationFilter) ───────────────

    /** Extract the user ID (JWT subject) as a UUID. */
    public UUID extractUserId(String token) {
        return UUID.fromString(jwtUtil.extractSubject(token));
    }

    /** Extract the role claim from a JWT token. */
    public UserRole extractRole(String token) {
        String roleName = jwtUtil.extractClaim(token, "role", String.class);
        return UserRole.valueOf(roleName);
    }

    /** Extract the phone claim from a JWT token. */
    public String extractPhone(String token) {
        return jwtUtil.extractClaim(token, "phone", String.class);
    }

    /** Delegate token validity check to JwtUtil. */
    public boolean isTokenValid(String token) {
        return jwtUtil.isTokenValid(token);
    }
}
