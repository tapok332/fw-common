package kh.karazin.foodwise.common.event.payload;

import java.util.UUID;

public record ReservationExpiredPayload(
        UUID reservationId,
        UUID boxId,
        UUID orderId,
        UUID profileId
) {}
