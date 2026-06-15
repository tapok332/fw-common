package kh.karazin.foodwise.common.dto.internal;

import java.time.Instant;
import java.util.UUID;

/**
 * Wire contract returned by {@code POST /internal/surprise-boxes/{boxId}/reserve}
 * in surprise-box-service. Consumed by order-service to confirm an order-linked
 * reservation was created (ADR 0015). No {@code ApiResponse} envelope (ADR 0010).
 *
 * @param reservationId surprise-box-service reservation id
 * @param boxId         the reserved surprise box
 * @param orderId       the order the reservation belongs to
 * @param expiresAt     when the ACTIVE reservation expires if payment is not secured
 */
public record InternalReservationDto(
        UUID reservationId,
        UUID boxId,
        UUID orderId,
        Instant expiresAt
) {}
