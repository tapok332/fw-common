package kh.karazin.foodwise.common.event.payload;

import kh.karazin.foodwise.common.money.Money;

import java.util.List;
import java.util.UUID;

public record OrderCreatedPayload(
        UUID orderId,
        UUID profileId,
        UUID storeId,
        String storeName,
        List<OrderItemPayload> items,
        Money totalPrice,
        String paymentType,
        String deliveryType,
        String deliveryAddress
) {
    public record OrderItemPayload(
            UUID itemId,
            UUID surpriseBoxId,
            String name,
            Money price,
            int quantity
    ) {}
}
