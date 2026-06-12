package kh.karazin.foodwise.common.tracing;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for {@link RequestIdFilter}.
 *
 * <p>The filter must:
 * <ol>
 *     <li>Use the client-supplied {@code X-Request-Id} header when present.</li>
 *     <li>Generate a fresh UUID when the header is missing or blank.</li>
 *     <li>Echo the chosen request id back via the response header.</li>
 *     <li>Populate {@code MDC[requestId]} for the downstream chain and clear it
 *         after the chain completes — even when the chain throws.</li>
 * </ol>
 */
class RequestIdFilterTest {

    private RequestIdFilter filter;
    private MockHttpServletResponse response;

    @BeforeEach
    void setUp() {
        filter = new RequestIdFilter();
        response = new MockHttpServletResponse();
        // Defensive — ensure no leftover state across tests.
        MDC.clear();
    }

    @AfterEach
    void tearDown() {
        MDC.clear();
    }

    @Test
    @DisplayName("Uses client-supplied X-Request-Id header when present")
    void should_use_client_request_id_when_present() throws Exception {
        String clientRequestId = "client-correlation-id-123";
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/anything");
        request.addHeader(RequestIdFilter.HEADER, clientRequestId);

        AtomicReference<String> mdcDuringChain = new AtomicReference<>();
        FilterChain chain = (req, res) -> mdcDuringChain.set(MDC.get(RequestIdFilter.MDC_KEY));

        filter.doFilter(request, response, chain);

        assertThat(mdcDuringChain.get()).isEqualTo(clientRequestId);
        assertThat(response.getHeader(RequestIdFilter.HEADER)).isEqualTo(clientRequestId);
    }

    @Test
    @DisplayName("Generates a UUID when X-Request-Id header is missing")
    void should_generate_uuid_when_header_missing() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/anything");

        AtomicReference<String> mdcDuringChain = new AtomicReference<>();
        FilterChain chain = (req, res) -> mdcDuringChain.set(MDC.get(RequestIdFilter.MDC_KEY));

        filter.doFilter(request, response, chain);

        String generated = mdcDuringChain.get();
        assertThat(generated).isNotNull();
        // Must be a valid UUID — throws IllegalArgumentException otherwise.
        UUID parsed = UUID.fromString(generated);
        assertThat(parsed.toString()).isEqualTo(generated);
        assertThat(response.getHeader(RequestIdFilter.HEADER)).isEqualTo(generated);
    }

    @Test
    @DisplayName("Generates a UUID when X-Request-Id header is blank")
    void should_generate_uuid_when_header_blank() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/anything");
        request.addHeader(RequestIdFilter.HEADER, "   ");

        AtomicReference<String> mdcDuringChain = new AtomicReference<>();
        FilterChain chain = (req, res) -> mdcDuringChain.set(MDC.get(RequestIdFilter.MDC_KEY));

        filter.doFilter(request, response, chain);

        String generated = mdcDuringChain.get();
        assertThat(generated).isNotNull();
        UUID.fromString(generated); // does not throw
        assertThat(response.getHeader(RequestIdFilter.HEADER)).isEqualTo(generated);
    }

    @Test
    @DisplayName("Clears MDC after the chain completes successfully (no thread-local leak)")
    void should_clear_mdc_after_successful_chain() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/anything");
        request.addHeader(RequestIdFilter.HEADER, "abc-123");

        filter.doFilter(request, response, new MockFilterChain());

        assertThat(MDC.get(RequestIdFilter.MDC_KEY)).isNull();
    }

    @Test
    @DisplayName("Clears MDC even when downstream chain throws (try/finally semantics)")
    void should_clear_mdc_when_chain_throws() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/anything");
        request.addHeader(RequestIdFilter.HEADER, "abc-456");

        FilterChain throwingChain = new FilterChain() {
            @Override
            public void doFilter(ServletRequest req, ServletResponse res)
                    throws IOException, ServletException {
                throw new ServletException("downstream boom");
            }
        };

        assertThatThrownBy(() -> filter.doFilter(request, response, throwingChain))
                .isInstanceOf(ServletException.class)
                .hasMessage("downstream boom");

        assertThat(MDC.get(RequestIdFilter.MDC_KEY)).isNull();
    }
}
