package kh.karazin.foodwise.common.dto.internal;

import java.util.UUID;

/**
 * Wire DTO for profile data exposed via profile-service internal endpoint
 * GET /internal/profiles/{userId}.
 *
 * <p>Returned directly (no {@code ApiResponse} wrapper) per ADR 0010.
 *
 * <p><b>About {@code email}:</b> profile-service does not store the email
 * (it lives in auth-service). The field is preserved on the wire for the
 * existing consumer (order-service) record-binding compatibility, but the
 * producer always emits {@code null}. Consumers needing the actual email
 * must look it up via {@code GET /internal/users/{userId}} on auth-service.
 * Removing the field is a deferred clean-up (ADR 0010 Followups).
 */
public record InternalProfileDto(
        UUID id,
        UUID userId,
        String name,
        String email
) {
}
