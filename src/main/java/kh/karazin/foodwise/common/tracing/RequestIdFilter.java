package kh.karazin.foodwise.common.tracing;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * Servlet filter that propagates a per-request correlation id across the
 * service mesh. Reads the {@code X-Request-Id} header from the inbound
 * request — if absent or blank, a fresh UUIDv4 is generated. The chosen
 * value is:
 *
 * <ul>
 *     <li>placed into the SLF4J {@link MDC} under {@link #MDC_KEY} so log
 *         appenders (e.g. {@code logging.pattern.level}) can render
 *         {@code %X{requestId}};</li>
 *     <li>echoed back to the caller via the response header so a client
 *         can correlate its own logs with server-side ones.</li>
 * </ul>
 *
 * <p>Runs at {@link Ordered#HIGHEST_PRECEDENCE} so subsequent filters
 * (auth, exception handlers) emit logs already tagged with {@code requestId}.
 *
 * <p>The MDC entry is cleared in a {@code finally} block to avoid
 * thread-local leakage across worker-thread reuse or virtual-thread
 * carrier-thread reassignment.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestIdFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-Request-Id";
    public static final String MDC_KEY = "requestId";

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String requestId = request.getHeader(HEADER);
        if (requestId == null || requestId.isBlank()) {
            requestId = UUID.randomUUID().toString();
        }

        MDC.put(MDC_KEY, requestId);
        response.setHeader(HEADER, requestId);

        try {
            chain.doFilter(request, response);
        } finally {
            MDC.remove(MDC_KEY);
        }
    }
}
