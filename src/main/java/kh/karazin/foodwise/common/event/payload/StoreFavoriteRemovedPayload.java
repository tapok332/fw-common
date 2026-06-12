package kh.karazin.foodwise.common.event.payload;

import java.time.Instant;
import java.util.UUID;

/**
 * Payload of {@code store-favorite.removed} domain event.
 */
public record StoreFavoriteRemovedPayload(
        UUID userId,
        UUID storeId,
        Instant removedAt
) {}
