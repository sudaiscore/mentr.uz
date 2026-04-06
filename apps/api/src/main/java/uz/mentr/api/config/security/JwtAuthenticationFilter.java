package uz.mentr.api.config.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;
import uz.mentr.api.auth.AuthenticatedPrincipal;
import uz.mentr.api.auth.TokenService;
import uz.mentr.api.user.UserRole;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

/**
 * Per-request JWT authentication filter.
 * <p>
 * Strategy: stateless — extracts userId, role, phone entirely from JWT claims.
 * No database lookup per request. The DB is only hit on /auth/me and business endpoints.
 * <p>
 * Sets {@link AuthenticatedPrincipal} as the authentication principal,
 * which controllers receive via {@code @AuthenticationPrincipal}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final TokenService tokenService;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        String token = extractBearerToken(request);

        if (StringUtils.hasText(token) && tokenService.isTokenValid(token)) {
            try {
                UUID userId = tokenService.extractUserId(token);
                UserRole role = tokenService.extractRole(token);
                String phone = tokenService.extractPhone(token);

                AuthenticatedPrincipal principal = new AuthenticatedPrincipal(userId, phone, role);

                var authentication = new UsernamePasswordAuthenticationToken(
                        principal,
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + role.name()))
                );

                SecurityContextHolder.getContext().setAuthentication(authentication);

            } catch (Exception e) {
                log.warn("Could not extract principal from JWT: {}", e.getMessage());
                SecurityContextHolder.clearContext();
            }
        }

        filterChain.doFilter(request, response);
    }

    private String extractBearerToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (StringUtils.hasText(header) && header.startsWith("Bearer ")) {
            return header.substring(7).trim();
        }
        return null;
    }
}
