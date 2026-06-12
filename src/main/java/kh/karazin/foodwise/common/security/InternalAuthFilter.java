package kh.karazin.foodwise.common.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Filter that verifies X-Internal-Token header matches the expected secret.
 * Ensures requests come through the gateway, not directly from external clients.
 */
@Slf4j
public class InternalAuthFilter extends OncePerRequestFilter {

    private final String expectedSecret;

    public InternalAuthFilter(String expectedSecret) {
        this.expectedSecret = expectedSecret;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI();

        // Skip token check for all /actuator/** endpoints — K8s probes
        // (/actuator/health/liveness, /actuator/health/readiness), Prometheus
        // scraping (/actuator/prometheus), info, metrics. Sensitive endpoints
        // are gated by Spring Boot's management.endpoints.web.exposure.include
        // allow-list, and /actuator/** is not exposed via the gateway, so it
        // remains intra-cluster only.
        if (path.startsWith("/actuator/")) {
            filterChain.doFilter(request, response);
            return;
        }

        String internalToken = request.getHeader("X-Internal-Token");
        if (internalToken == null || !internalToken.equals(expectedSecret)) {
            log.warn("Missing or invalid X-Internal-Token for path: {}", path);
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("application/json");
            response.getWriter().write(
                    "{\"success\":false,\"error\":{\"code\":\"forbidden\",\"message\":\"Direct access not allowed\"}}");
            return;
        }

        filterChain.doFilter(request, response);
    }
}
