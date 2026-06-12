package kh.karazin.foodwise.common.event.payload;

import kh.karazin.foodwise.common.money.Money;

import java.util.UUID;

public record OrderCompletedPayload(
        UUID orderId,
        UUID profileId,
        UUID storeId,
        Money totalPrice,
        int itemCount
) {}
