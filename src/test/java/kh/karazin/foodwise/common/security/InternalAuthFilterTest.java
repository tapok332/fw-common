package kh.karazin.foodwise.common.security;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import jakarta.servlet.http.HttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/**
 * Unit tests for {@link InternalAuthFilter}.
 *
 * <p>The filter must skip the X-Internal-Token check for all {@code /actuator/**} paths
 * (Kubernetes liveness/readiness probes, Prometheus metrics scraping, etc.) — exposing
 * only {@code /actuator/health} broke probes once Spring Boot started routing them to
 * sub-paths {@code /actuator/health/liveness} and {@code /actuator/health/readiness}.
 *
 * <p>Sensitive actuator endpoints stay safe via Spring Boot's
 * {@code management.endpoints.web.exposure.include} allow-list, not via this filter.
 */
class InternalAuthFilterTest {

    private static final String SECRET = "test-internal-secret";

    private InternalAuthFilter filter;
    private MockHttpServletResponse response;
    private MockFilterChain chain;

    @BeforeEach
    void setUp() {
        filter = new InternalAuthFilter(SECRET);
        response = new MockHttpServletResponse();
        chain = new MockFilterChain();
    }

    @Test
    @DisplayName("Skips token check for /actuator/health (root probe)")
    void should_skip_for_actuator_health_root() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/actuator/health");
        FilterChain chainSpy = mock(FilterChain.class);

        filter.doFilter(request, response, chainSpy);

        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_OK);
        verify(chainSpy, times(1)).doFilter(any(), any());
    }

    @Test
    @DisplayName("Skips token check for /actuator/health/liveness (K8s liveness probe)")
    void should_skip_for_actuator_health_liveness() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/actuator/health/liveness");
        FilterChain chainSpy = mock(FilterChain.class);

        filter.doFilter(request, response, chainSpy);

        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_OK);
        verify(chainSpy, times(1)).doFilter(any(), any());
    }

    @Test
    @DisplayName("Skips token check for /actuator/health/readiness (K8s readiness probe)")
    void should_skip_for_actuator_health_readiness() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/actuator/health/readiness");
        FilterChain chainSpy = mock(FilterChain.class);

        filter.doFilter(request, response, chainSpy);

        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_OK);
        verify(chainSpy, times(1)).doFilter(any(), any());
    }

    @Test
    @DisplayName("Skips token check for /actuator/info")
    void should_skip_for_actuator_info() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/actuator/info");
        FilterChain chainSpy = mock(FilterChain.class);

        filter.doFilter(request, response, chainSpy);

        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_OK);
        verify(chainSpy, times(1)).doFilter(any(), any());
    }

    @Test
    @DisplayName("Skips token check for /actuator/prometheus (Prometheus scraping)")
    void should_skip_for_actuator_prometheus() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/actuator/prometheus");
        FilterChain chainSpy = mock(FilterChain.class);

        filter.doFilter(request, response, chainSpy);

        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_OK);
        verify(chainSpy, times(1)).doFilter(any(), any());
    }

    @Test
    @DisplayName("Skips token check for any /actuator/** path (covered by Spring exposure config)")
    void should_skip_for_arbitrary_actuator_subpath() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/actuator/metrics/jvm.memory.used");
        FilterChain chainSpy = mock(FilterChain.class);

        filter.doFilter(request, response, chainSpy);

        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_OK);
        verify(chainSpy, times(1)).doFilter(any(), any());
    }

    @Test
    @DisplayName("Rejects business endpoint without X-Internal-Token header (403)")
    void should_reject_business_endpoint_without_token() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/users");
        FilterChain chainSpy = mock(FilterChain.class);

        filter.doFilter(request, response, chainSpy);

        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_FORBIDDEN);
        verify(chainSpy, never()).doFilter(any(), any());
    }

    @Test
    @DisplayName("Rejects business endpoint with wrong X-Internal-Token (403)")
    void should_reject_business_endpoint_with_wrong_token() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/users");
        request.addHeader("X-Internal-Token", "wrong-secret");
        FilterChain chainSpy = mock(FilterChain.class);

        filter.doFilter(request, response, chainSpy);

        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_FORBIDDEN);
        verify(chainSpy, never()).doFilter(any(), any());
    }

    @Test
    @DisplayName("Allows business endpoint with correct X-Internal-Token")
    void should_allow_business_endpoint_with_correct_token() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/users");
        request.addHeader("X-Internal-Token", SECRET);
        FilterChain chainSpy = mock(FilterChain.class);

        filter.doFilter(request, response, chainSpy);

        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_OK);
        verify(chainSpy, times(1)).doFilter(any(), any());
    }
}
