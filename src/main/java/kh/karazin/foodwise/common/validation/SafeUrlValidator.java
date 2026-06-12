package kh.karazin.foodwise.common.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Set;

/**
 * Validator for {@link SafeUrl}.
 *
 * <p>Strategy:
 * <ol>
 *   <li>{@code null} / blank → pass (combine with {@code @NotBlank} when value is required).</li>
 *   <li>Reject any string containing ASCII control characters (rules out {@code java\nscript:} bypasses).</li>
 *   <li>If trimmed value starts with {@code /} but not {@code //} — relative path, accept (when allowed).</li>
 *   <li>Parse via {@link URI}; require a non-null scheme matching the configured whitelist
 *       (default: {@code https}, optionally {@code http}).</li>
 *   <li>Anything else (no scheme, protocol-relative, malformed, scheme outside whitelist) → reject.</li>
 * </ol>
 */
public class SafeUrlValidator implements ConstraintValidator<SafeUrl, String> {

    private static final Set<String> ALWAYS_ALLOWED_SCHEMES = Set.of("https");
    private static final String HTTP_SCHEME = "http";

    private boolean allowRelative;
    private boolean allowHttp;

    @Override
    public void initialize(SafeUrl annotation) {
        this.allowRelative = annotation.allowRelative();
        this.allowHttp = annotation.allowHttp();
    }

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }

        var trimmed = value.strip();
        if (trimmed.isEmpty()) {
            return true;
        }

        // Reject any control character anywhere in the string —
        // prevents bypasses like "java\nscript:..." or embedded NULs.
        if (containsControlChar(value)) {
            return false;
        }

        // Reject backslash-prefixed legacy IE quirk URLs.
        if (trimmed.startsWith("\\")) {
            return false;
        }

        // Relative path: starts with single '/' (but not '//' which is protocol-relative).
        if (trimmed.startsWith("/")) {
            if (trimmed.startsWith("//")) {
                return false;
            }
            return allowRelative;
        }

        // Absolute URL — must parse and have a whitelisted scheme.
        URI uri;
        try {
            uri = new URI(trimmed);
        } catch (URISyntaxException e) {
            return false;
        }

        var scheme = uri.getScheme();
        if (scheme == null) {
            return false;
        }

        var lowered = scheme.toLowerCase(Locale.ROOT);
        if (ALWAYS_ALLOWED_SCHEMES.contains(lowered)) {
            return true;
        }
        return allowHttp && HTTP_SCHEME.equals(lowered);
    }

    private static boolean containsControlChar(String s) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c < 0x20 || c == 0x7F) {
                return true;
            }
        }
        return false;
    }
}
