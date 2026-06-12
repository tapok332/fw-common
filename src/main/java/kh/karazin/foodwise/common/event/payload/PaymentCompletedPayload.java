package kh.karazin.foodwise.common.event.payload;

import kh.karazin.foodwise.common.money.Money;

import java.util.UUID;

public record PaymentCompletedPayload(
        UUID paymentId,
        UUID orderId,
        UUID profileId,
        Money amount,
        String transactionId
) {}
