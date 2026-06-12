package kh.karazin.foodwise.common.event.payload;

import java.util.UUID;

public record StoreUpdatedPayload(
        UUID storeId,
        String name,
        String address,
        Double latitude,
        Double longitude
) {}
