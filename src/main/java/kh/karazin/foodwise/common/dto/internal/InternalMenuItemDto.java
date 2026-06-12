package kh.karazin.foodwise.common.dto.internal;

import kh.karazin.foodwise.common.money.Money;

import java.util.UUID;

/**
 * Wire DTO for menu item data exposed via store-service internal endpoint
 * GET /internal/menu-items/{itemId}.
 *
 * <p>Stable contract between store-service and consumers (cart-service).
 * Producer DTO ({@code StoreMenuItemDto}) may evolve independently — this
 * record is the minimum subset that callers actually consume.
 */
public record InternalMenuItemDto(
        UUID id,
        String name,
        Money price,
        String imageUrl,
        UUID storeId,
        Boolean available
) {
}
