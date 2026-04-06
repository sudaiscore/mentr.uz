package uz.mentr.api.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import uz.mentr.api.auth.dto.*;
import uz.mentr.api.common.response.ApiResponse;

/**
 * Authentication endpoints.
 *
 * <p>Public:   POST /api/v1/auth/login, POST /api/v1/auth/refresh
 * <p>Secured:  POST /api/v1/auth/logout, GET /api/v1/auth/me,
 *              POST /api/v1/auth/change-password
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    // ─── POST /api/v1/auth/login ───────────────────────────────────────────

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest
    ) {
        String ip = extractClientIp(httpRequest);
        LoginResponse response = authService.login(request, ip);
        return ResponseEntity.ok(ApiResponse.ok(response, "Login successful"));
    }

    // ─── POST /api/v1/auth/refresh ────────────────────────────────────────

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<LoginResponse>> refresh(
            @Valid @RequestBody RefreshTokenRequest request
    ) {
        LoginResponse response = authService.refreshToken(request);
        return ResponseEntity.ok(ApiResponse.ok(response, "Token refreshed"));
    }

    // ─── POST /api/v1/auth/logout ─────────────────────────────────────────

    @PostMapping("/logout")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Void>> logout(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @Valid @RequestBody LogoutRequest request
    ) {
        authService.logout(principal.userId(), request);
        return ResponseEntity.ok(ApiResponse.ok(null, "Logged out successfully"));
    }

    // ─── GET /api/v1/auth/me ──────────────────────────────────────────────

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<MeResponse>> me(
            @AuthenticationPrincipal AuthenticatedPrincipal principal
    ) {
        MeResponse response = authService.me(principal.userId());
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    // ─── POST /api/v1/auth/change-password ───────────────────────────────

    @PostMapping("/change-password")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @Valid @RequestBody ChangePasswordRequest request
    ) {
        authService.changePassword(principal.userId(), request);
        return ResponseEntity.ok(ApiResponse.ok(null, "Password changed successfully"));
    }

    // ─── POST /api/v1/auth/register ─────────────────────────────────────

    /**
     * Public endpoint: register a new teacher account.
     * Atomically creates User + TeacherProfile, then issues JWT tokens
     * (immediate login — same response shape as /login).
     * Returns HTTP 201 Created.
     */
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<LoginResponse>> register(
            @Valid @RequestBody RegisterTeacherRequest request
    ) {
        LoginResponse response = authService.registerTeacher(request);
        return ResponseEntity
                .status(org.springframework.http.HttpStatus.CREATED)
                .body(ApiResponse.ok(response, "Registration successful — you are now logged in"));
    }

    // ─── Helpers ──────────────────────────────────────────────────────────

    /**
     * Extract the real client IP, handling reverse-proxy X-Forwarded-For.
     */
    private String extractClientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            return xff.split(",")[0].trim();   // first IP in the chain is the real client
        }
        return request.getRemoteAddr();
    }
}
