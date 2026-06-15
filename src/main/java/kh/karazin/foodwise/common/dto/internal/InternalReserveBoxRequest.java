package kh.karazin.foodwise.common.dto.internal;

import java.util.UUID;

/**
 * Request body for {@code POST /internal/surprise-boxes/{boxId}/reserve} in
 * surprise-box-service. Sent by order-service to create an order-linked
 * reservation that holds stock for an order awaiting payment (ADR 0015).
 *
 * @param orderId   the order the reservation is created for
 * @param profileId the owning profile
 */
public record InternalReserveBoxRequest(
        UUID orderId,
        UUID profileId
) {}
