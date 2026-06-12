package kh.karazin.foodwise.common.security;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class XUserHeadersAuthFilterTest {

    private XUserHeadersAuthFilter filter;
    private MockHttpServletResponse response;
    private MockFilterChain chain;

    @BeforeEach
    void setUp() {
        filter = new XUserHeadersAuthFilter();
        response = new MockHttpServletResponse();
        chain = new MockFilterChain();
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Sets Authentication with ROLE_ADMIN authority when X-User-Id and X-User-Roles=ADMIN are present")
    void should_set_authentication_with_admin_role() throws Exception {
        UUID userId = UUID.randomUUID();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/devices");
        request.addHeader(XUserHeadersAuthFilter.USER_ID_HEADER, userId.toString());
        request.addHeader(XUserHeadersAuthFilter.USER_ROLES_HEADER, "ADMIN");

        filter.doFilter(request, response, chain);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertThat(auth).isNotNull();
        assertThat(auth.isAuthenticated()).isTrue();
        assertThat(auth.getPrincipal()).isEqualTo(userId);
        assertThat(auth.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_ADMIN");
    }

    @Test
    @DisplayName("Sets Authentication with empty authorities when X-User-Roles header is absent")
    void should_set_authentication_with_no_roles_when_roles_header_missing() throws Exception {
        UUID userId = UUID.randomUUID();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/profile");
        request.addHeader(XUserHeadersAuthFilter.USER_ID_HEADER, userId.toString());

        filter.doFilter(request, response, chain);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertThat(auth).isNotNull();
        assertThat(auth.isAuthenticated()).isTrue();
        assertThat(auth.getPrincipal()).isEqualTo(userId);
        assertThat(auth.getAuthorities()).isEmpty();
    }

    @Test
    @DisplayName("Parses multiple comma-separated roles into separate ROLE_ authorities")
    void should_parse_multiple_csv_roles() throws Exception {
        UUID userId = UUID.randomUUID();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/admin");
        request.addHeader(XUserHeadersAuthFilter.USER_ID_HEADER, userId.toString());
        request.addHeader(XUserHeadersAuthFilter.USER_ROLES_HEADER, "ADMIN,CLIENT");

        filter.doFilter(request, response, chain);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertThat(auth).isNotNull();
        assertThat(auth.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("ROLE_ADMIN", "ROLE_CLIENT");
    }

    @Test
    @DisplayName("Leaves SecurityContext empty when X-User-Id header is absent")
    void should_leave_security_context_empty_when_user_id_missing() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/public");

        FilterChain chainSpy = mock(FilterChain.class);
        filter.doFilter(request, response, chainSpy);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(chainSpy, times(1)).doFilter(any(), any());
    }

    @Test
    @DisplayName("Leaves SecurityContext empty when X-User-Id is not a valid UUID")
    void should_leave_security_context_empty_when_user_id_invalid() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/devices");
        request.addHeader(XUserHeadersAuthFilter.USER_ID_HEADER, "not-a-uuid");
        request.addHeader(XUserHeadersAuthFilter.USER_ROLES_HEADER, "ADMIN");

        FilterChain chainSpy = mock(FilterChain.class);
        filter.doFilter(request, response, chainSpy);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(chainSpy, times(1)).doFilter(any(), any());
    }

    @Test
    @DisplayName("Skips filter for /internal/** paths (handled by InternalAuthFilter)")
    void should_skip_filter_for_internal_paths() throws Exception {
        UUID userId = UUID.randomUUID();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/internal/sync");
        request.addHeader(XUserHeadersAuthFilter.USER_ID_HEADER, userId.toString());
        request.addHeader(XUserHeadersAuthFilter.USER_ROLES_HEADER, "ADMIN");

        filter.doFilter(request, response, chain);

        // shouldNotFilter returns true → doFilterInternal never executes → no Authentication set
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    @DisplayName("Skips filter for /actuator/** paths (public probes)")
    void should_skip_filter_for_actuator_paths() throws Exception {
        UUID userId = UUID.randomUUID();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/actuator/health");
        request.addHeader(XUserHeadersAuthFilter.USER_ID_HEADER, userId.toString());
        request.addHeader(XUserHeadersAuthFilter.USER_ROLES_HEADER, "ADMIN");

        filter.doFilter(request, response, chain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    @DisplayName("Trims whitespace and ignores empty entries in roles CSV")
    void should_trim_whitespace_in_roles_csv() throws Exception {
        UUID userId = UUID.randomUUID();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/devices");
        request.addHeader(XUserHeadersAuthFilter.USER_ID_HEADER, userId.toString());
        request.addHeader(XUserHeadersAuthFilter.USER_ROLES_HEADER, " ADMIN , CLIENT , ");

        filter.doFilter(request, response, chain);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertThat(auth).isNotNull();
        assertThat(auth.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("ROLE_ADMIN", "ROLE_CLIENT");
    }

    @Test
    @DisplayName("Sets Authentication with empty authorities when X-User-Roles header is blank string")
    void should_handle_blank_roles_header() throws Exception {
        UUID userId = UUID.randomUUID();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/profile");
        request.addHeader(XUserHeadersAuthFilter.USER_ID_HEADER, userId.toString());
        request.addHeader(XUserHeadersAuthFilter.USER_ROLES_HEADER, "");

        filter.doFilter(request, response, chain);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertThat(auth).isNotNull();
        assertThat(auth.getPrincipal()).isEqualTo(userId);
        assertThat(auth.getAuthorities()).isEmpty();
    }

    @Test
    @DisplayName("Always invokes downstream filter chain regardless of header presence")
    void should_always_proceed_chain() throws Exception {
        FilterChain chainSpy = mock(FilterChain.class);

        MockHttpServletRequest req1 = new MockHttpServletRequest("GET", "/api/x");
        req1.addHeader(XUserHeadersAuthFilter.USER_ID_HEADER, UUID.randomUUID().toString());
        filter.doFilter(req1, response, chainSpy);

        MockHttpServletRequest req2 = new MockHttpServletRequest("GET", "/api/y");
        // no headers
        filter.doFilter(req2, new MockHttpServletResponse(), chainSpy);

        verify(chainSpy, times(2)).doFilter(any(), any());
    }

    @Test
    @DisplayName("Uppercases lowercase role values to match Spring ROLE_ convention")
    void should_uppercase_roles() throws Exception {
        UUID userId = UUID.randomUUID();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/devices");
        request.addHeader(XUserHeadersAuthFilter.USER_ID_HEADER, userId.toString());
        request.addHeader(XUserHeadersAuthFilter.USER_ROLES_HEADER, "admin,client");

        filter.doFilter(request, response, chain);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertThat(auth).isNotNull();
        List<String> authorities = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();
        assertThat(authorities).containsExactlyInAnyOrder("ROLE_ADMIN", "ROLE_CLIENT");
    }
}
