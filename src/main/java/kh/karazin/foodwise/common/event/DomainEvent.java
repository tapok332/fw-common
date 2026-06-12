package kh.karazin.foodwise.common.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Unified envelope structure for all Kafka events.
 *
 * @param eventId       unique event identifier
 * @param eventType     event type (e.g. "user.created")
 * @param timestamp     event creation timestamp
 * @param source        source service name
 * @param correlationId correlation identifier for linking events within a single operation
 * @param payload       event payload
 */
public record DomainEvent<T>(
        UUID eventId,
        String eventType,
        Instant timestamp,
        String source,
        UUID correlationId,
        T payload
) {
    public static <T> DomainEvent<T> create(String eventType, String source, T payload) {
        return new DomainEvent<>(
                UUID.randomUUID(),
                eventType,
                Instant.now(),
                source,
                UUID.randomUUID(),
                payload
        );
    }

    public static <T> DomainEvent<T> create(String eventType, String source, UUID correlationId, T payload) {
        return new DomainEvent<>(
                UUID.randomUUID(),
                eventType,
                Instant.now(),
                source,
                correlationId,
                payload
        );
    }
}
