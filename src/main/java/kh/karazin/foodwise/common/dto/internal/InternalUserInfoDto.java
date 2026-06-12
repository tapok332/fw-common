package kh.karazin.foodwise.common.dto.internal;

import java.util.UUID;

/**
 * Wire DTO for user identity data exposed via auth-service internal endpoint
 * GET /internal/users/{userId}.
 *
 * <p>Returned directly (no {@code ApiResponse} wrapper) per ADR 0010.
 * Roles are intentionally omitted — see ADR 0010 for rationale (no
 * downstream consumers today; adding a field later is non-breaking).
 */
public record InternalUserInfoDto(
        UUID id,
        String email,
        Boolean isActive
) {
}
