package kh.karazin.foodwise.common.dto.internal;

import kh.karazin.foodwise.common.money.Money;

import java.util.UUID;

/**
 * Wire DTO for surprise-box data exposed via surprisebox-service internal endpoint
 * GET /internal/surprise-boxes/{boxId}.
 *
 * <p>Stable contract between surprisebox-service and order-service. Only fields
 * actually consumed downstream are included.
 */
public record InternalSurpriseBoxDto(
        UUID id,
        String title,
        Money price,
        Integer stock,
        String imageUrl,
        StoreRef store,
        InternalLocationDto location
) {

    /**
     * Embedded store reference as nested in surprise-box payloads.
     */
    public record StoreRef(
            UUID storeId,
            String name
    ) {
    }
}
