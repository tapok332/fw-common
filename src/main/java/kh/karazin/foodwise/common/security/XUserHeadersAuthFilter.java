package kh.karazin.foodwise.common.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.web.authentication.preauth.PreAuthenticatedAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * Reads X-User-Id and X-User-Roles headers (set by the API gateway after JWT
 * validation) and populates the Spring SecurityContext with a
 * PreAuthenticatedAuthenticationToken. This makes @PreAuthorize / hasRole(...)
 * work in downstream services that trust gateway-injected headers.
 *
 * Skips /internal/** (handled by InternalAuthFilter) and /actuator/** (probes).
 *
 * Header contract (set by fw-gateway JwtAuthenticationFilter):
 *   X-User-Id    : UUID string (subject claim)
 *   X-User-Roles : CSV of role names without ROLE_ prefix, e.g. "ADMIN,CLIENT"
 */
@Slf4j
public class XUserHeadersAuthFilter extends OncePerRequestFilter {

    public static final String USER_ID_HEADER = "X-User-Id";
    public static final String USER_ROLES_HEADER = "X-User-Roles";

    private static final String ROLE_PREFIX = "ROLE_";

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path.startsWith("/internal/") || path.startsWith("/actuator/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String userIdHeader = request.getHeader(USER_ID_HEADER);

        if (userIdHeader != null && !userIdHeader.isBlank()) {
            try {
                UUID userId = UUID.fromString(userIdHeader);
                List<GrantedAuthority> authorities = parseRoles(request.getHeader(USER_ROLES_HEADER));
                Authentication auth = new PreAuthenticatedAuthenticationToken(userId, null, authorities);
                SecurityContextHolder.getContext().setAuthentication(auth);
            } catch (IllegalArgumentException e) {
                log.warn("Invalid {} header value, skipping authentication: {}", USER_ID_HEADER, userIdHeader);
            }
        }

        chain.doFilter(request, response);
    }

    private List<GrantedAuthority> parseRoles(String rolesHeader) {
        if (rolesHeader == null || rolesHeader.isBlank()) {
            return List.of();
        }
        return Arrays.stream(rolesHeader.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(role -> ROLE_PREFIX + role.toUpperCase())
                .map(SimpleGrantedAuthority::new)
                .map(GrantedAuthority.class::cast)
                .toList();
    }
}
