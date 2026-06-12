package kh.karazin.foodwise.common.event.payload;

import java.util.UUID;

public record StockUpdatedPayload(
        UUID boxId,
        UUID storeId,
        int newStock,
        int previousStock
) {}
