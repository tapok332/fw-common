package kh.karazin.foodwise.common.validation;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class SafeUrlValidatorTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    // ---- Holder DTOs --------------------------------------------------------

    private record Default(@SafeUrl String url) {}

    private record HttpsOnly(@SafeUrl(allowHttp = false) String url) {}

    private record NoRelative(@SafeUrl(allowRelative = false) String url) {}

    // ---- Helpers ------------------------------------------------------------

    private static Set<ConstraintViolation<Default>> validateDefault(String value) {
        return validator.validate(new Default(value));
    }

    // =========================================================================
    // Valid inputs
    // =========================================================================

    @Nested
    @DisplayName("Valid URLs pass")
    class ValidUrls {

        @ParameterizedTest
        @ValueSource(strings = {
                "https://example.com",
                "https://example.com/path/to/resource",
                "https://sub.example.com:8443/path?query=1#frag",
                "https://example.com/img.jpg",
                "HTTPS://EXAMPLE.COM",
                "Https://Example.com"
        })
        void should_accept_https_urls(String url) {
            assertThat(validateDefault(url)).isEmpty();
        }

        @ParameterizedTest
        @ValueSource(strings = {
                "http://example.com",
                "http://example.com/img.jpg",
                "HTTP://EXAMPLE.COM"
        })
        void should_accept_http_urls_when_allowed(String url) {
            assertThat(validateDefault(url)).isEmpty();
        }

        @ParameterizedTest
        @ValueSource(strings = {
                "/static/img.jpg",
                "/api/v1/devices",
                "/path/to/resource?q=1",
                "/"
        })
        void should_accept_relative_paths_starting_with_slash(String url) {
            assertThat(validateDefault(url)).isEmpty();
        }

        @ParameterizedTest
        @ValueSource(strings = {
                "",
                "   ",
                "\t",
                "\n"
        })
        void should_accept_blank_strings(String url) {
            // Combined with @NotBlank in DTO if non-blank required
            assertThat(validateDefault(url)).isEmpty();
        }

        @org.junit.jupiter.api.Test
        void should_accept_null() {
            assertThat(validateDefault(null)).isEmpty();
        }
    }

    // =========================================================================
    // Dangerous schemes (XSS / data exfiltration)
    // =========================================================================

    @Nested
    @DisplayName("Dangerous schemes are rejected")
    class DangerousSchemes {

        @ParameterizedTest
        @ValueSource(strings = {
                "javascript:alert(1)",
                "JAVASCRIPT:alert(1)",
                "JaVaScRiPt:alert(1)",
                "javascript:void(0)",
                "javascript://comment%0Aalert(1)"
        })
        void should_reject_javascript_scheme_case_insensitive(String url) {
            assertThat(validateDefault(url)).isNotEmpty();
        }

        @ParameterizedTest
        @ValueSource(strings = {
                "data:text/html,<script>alert(1)</script>",
                "data:text/html;base64,PHNjcmlwdD5hbGVydCgxKTwvc2NyaXB0Pg==",
                "DATA:text/html,foo",
                "data:image/svg+xml,<svg onload=alert(1)>"
        })
        void should_reject_data_scheme(String url) {
            assertThat(validateDefault(url)).isNotEmpty();
        }

        @ParameterizedTest
        @ValueSource(strings = {
                "file:///etc/passwd",
                "file://C:/Windows/System32",
                "FILE:///etc/passwd"
        })
        void should_reject_file_scheme(String url) {
            assertThat(validateDefault(url)).isNotEmpty();
        }

        @ParameterizedTest
        @ValueSource(strings = {
                "vbscript:msgbox(1)",
                "VBSCRIPT:msgbox(1)"
        })
        void should_reject_vbscript_scheme(String url) {
            assertThat(validateDefault(url)).isNotEmpty();
        }

        @ParameterizedTest
        @ValueSource(strings = {
                "ftp://example.com/file",
                "gopher://example.com",
                "ldap://example.com",
                "jar:https://example.com/foo.jar!/bar",
                "ssh://user@host"
        })
        void should_reject_other_schemes(String url) {
            assertThat(validateDefault(url)).isNotEmpty();
        }
    }

    // =========================================================================
    // Edge cases / bypass attempts
    // =========================================================================

    @Nested
    @DisplayName("Bypass attempts are rejected")
    class BypassAttempts {

        @org.junit.jupiter.api.Test
        void should_reject_protocol_relative_url() {
            // //evil.com inherits the page's scheme — not a safe relative URL
            assertThat(validateDefault("//evil.com/payload")).isNotEmpty();
        }

        @org.junit.jupiter.api.Test
        void should_reject_backslash_url_legacy_ie_quirk() {
            assertThat(validateDefault("\\\\evil.com")).isNotEmpty();
        }

        @org.junit.jupiter.api.Test
        void should_reject_url_encoded_javascript_payload() {
            // %6Aavascript: — URI parser will not see "javascript:" as scheme
            // (no proper scheme syntax pre-colon), so it must fail whitelist
            assertThat(validateDefault("%6Aavascript:alert(1)")).isNotEmpty();
        }

        @org.junit.jupiter.api.Test
        void should_reject_javascript_with_leading_whitespace() {
            assertThat(validateDefault("  javascript:alert(1)")).isNotEmpty();
        }

        @org.junit.jupiter.api.Test
        void should_reject_malformed_string_without_scheme_or_slash() {
            assertThat(validateDefault("not-a-url")).isNotEmpty();
        }

        @org.junit.jupiter.api.Test
        void should_reject_string_with_control_chars_in_scheme() {
            // Embedded null byte / newline — defenders' classic
            assertThat(validateDefault("java\nscript:alert(1)")).isNotEmpty();
            assertThat(validateDefault("java\0script:alert(1)")).isNotEmpty();
        }

        @org.junit.jupiter.api.Test
        void should_reject_mailto_and_tel() {
            assertThat(validateDefault("mailto:user@example.com")).isNotEmpty();
            assertThat(validateDefault("tel:+15551234567")).isNotEmpty();
        }
    }

    // =========================================================================
    // Configuration flags
    // =========================================================================

    @Nested
    @DisplayName("Configuration flags")
    class Configuration {

        @org.junit.jupiter.api.Test
        void should_reject_http_when_allowHttp_false() {
            var violations = validator.validate(new HttpsOnly("http://example.com"));
            assertThat(violations).isNotEmpty();
        }

        @org.junit.jupiter.api.Test
        void should_accept_https_when_allowHttp_false() {
            var violations = validator.validate(new HttpsOnly("https://example.com"));
            assertThat(violations).isEmpty();
        }

        @org.junit.jupiter.api.Test
        void should_reject_relative_when_allowRelative_false() {
            var violations = validator.validate(new NoRelative("/static/img.jpg"));
            assertThat(violations).isNotEmpty();
        }

        @org.junit.jupiter.api.Test
        void should_accept_absolute_when_allowRelative_false() {
            var violations = validator.validate(new NoRelative("https://example.com/img.jpg"));
            assertThat(violations).isEmpty();
        }
    }
}
