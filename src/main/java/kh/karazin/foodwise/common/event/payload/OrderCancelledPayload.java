package kh.karazin.foodwise.common.event.payload;

import java.util.List;
import java.util.UUID;

public record OrderCancelledPayload(
        UUID orderId,
        UUID profileId,
        UUID storeId,
        String reason,
        List<CancelledItemPayload> items
) {
    public record CancelledItemPayload(
            UUID surpriseBoxId,
            int quantity
    ) {}
}
