package kh.karazin.foodwise.common.event.payload;

import kh.karazin.foodwise.common.money.Money;

import java.util.UUID;

public record MenuItemUpdatedPayload(
        UUID menuItemId,
        UUID storeId,
        String name,
        Money price,
        String imageUrl,
        boolean available
) {}
