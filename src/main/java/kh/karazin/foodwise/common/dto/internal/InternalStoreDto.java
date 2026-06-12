package kh.karazin.foodwise.common.dto.internal;

import kh.karazin.foodwise.common.money.Money;

import java.util.UUID;

/**
 * Wire DTO for store data exposed via store-service internal endpoint
 * GET /internal/stores/{storeId}.
 *
 * <p>Stable contract between store-service and consumers (order-service,
 * surprisebox-service). Only fields actually consumed downstream are included.
 */
public record InternalStoreDto(
        UUID id,
        String name,
        String imageUrl,
        InternalLocationDto location,
        Money deliveryFee,
        Money minOrderAmount
) {
}
