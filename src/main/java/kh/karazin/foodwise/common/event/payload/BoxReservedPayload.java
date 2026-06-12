package kh.karazin.foodwise.common.event.payload;

import java.time.Instant;
import java.util.UUID;

public record BoxReservedPayload(
        UUID reservationId,
        UUID boxId,
        UUID orderId,
        UUID profileId,
        int quantity,
        Instant expiresAt
) {}
