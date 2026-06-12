package kh.karazin.foodwise.common.event.payload;

import java.util.UUID;

public record PaymentFailedPayload(
        UUID paymentId,
        UUID orderId,
        UUID profileId,
        String reason
) {}
