package kh.karazin.foodwise.common.event.payload;

import java.time.Instant;
import java.util.UUID;

/**
 * Payload of {@code store-favorite.added} domain event.
 */
public record StoreFavoriteAddedPayload(
        UUID userId,
        UUID storeId,
        Instant addedAt
) {}
