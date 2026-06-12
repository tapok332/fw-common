package kh.karazin.foodwise.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import static java.lang.annotation.ElementType.ANNOTATION_TYPE;
import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.ElementType.PARAMETER;
import static java.lang.annotation.ElementType.RECORD_COMPONENT;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

/**
 * Validates that a URL string uses only safe schemes, blocking XSS / open-redirect /
 * data-exfiltration vectors such as {@code javascript:}, {@code data:}, {@code file:},
 * {@code vbscript:}, etc.
 *
 * <p>By default accepts:
 * <ul>
 *   <li>{@code https://...} — always allowed</li>
 *   <li>{@code http://...} — allowed when {@link #allowHttp()} is {@code true}</li>
 *   <li>relative paths starting with {@code /} (but not {@code //}) — allowed when {@link #allowRelative()} is {@code true}</li>
 *   <li>{@code null}, empty, or blank strings — passes (combine with {@code @NotBlank} when value is required)</li>
 * </ul>
 *
 * <p>Everything else (including protocol-relative {@code //evil.com}, malformed strings,
 * {@code mailto:}, {@code tel:}, {@code ftp:}, …) is rejected.
 *
 * <p>Typical usage on DTO record components:
 * <pre>
 * public record CreateProductRequest(
 *         &#64;NotBlank &#64;SafeUrl String imageUrl,
 *         &#64;SafeUrl(allowHttp = false) String websiteUrl) {}
 * </pre>
 */
@Documented
@Target({FIELD, METHOD, PARAMETER, RECORD_COMPONENT, ANNOTATION_TYPE})
@Retention(RUNTIME)
@Constraint(validatedBy = SafeUrlValidator.class)
public @interface SafeUrl {

    String message() default "URL has unsafe or unsupported scheme";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    /**
     * Whether relative paths starting with {@code /} (e.g. {@code /static/img.jpg}) are accepted.
     * Defaults to {@code true} for static-asset and signed-path use cases.
     * Note: protocol-relative URLs ({@code //host/path}) are always rejected regardless.
     */
    boolean allowRelative() default true;

    /**
     * Whether plain {@code http://} URLs are accepted in addition to {@code https://}.
     * Defaults to {@code true}; set to {@code false} to enforce HTTPS-only.
     */
    boolean allowHttp() default true;
}
