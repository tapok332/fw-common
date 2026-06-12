package kh.karazin.foodwise.common.outbox;

import kh.karazin.foodwise.common.event.DomainEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.UUID;

/**
 * Scheduled task — publishes unpublished Outbox events to Kafka.
 * Each service creates a bean of this class with its own KafkaTemplate.
 */
@Slf4j
@RequiredArgsConstructor
public class OutboxPublisher {

    private final OutboxEventRepository outboxRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final JsonMapper objectMapper;

    /**
     * Save event to outbox table (within current transaction).
     */
    @Transactional
    public void saveEvent(String topic, String key, String eventType, Object payload, UUID correlationId) {
        try {
            String json = objectMapper.writeValueAsString(payload);
            OutboxEvent event = OutboxEvent.builder()
                    .eventType(eventType)
                    .topic(topic)
                    .eventKey(key)
                    .payload(json)
                    .correlationId(correlationId)
                    .build();
            outboxRepository.save(event);
        } catch (Exception e) {
            log.error("Failed to save outbox event: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to save outbox event", e);
        }
    }

    /**
     * Publish pending events (every 500ms).
     */
    @Scheduled(fixedDelay = 500)
    @Transactional
    public void publishPendingEvents() {
        var events = outboxRepository.findByPublishedFalseOrderByCreatedAtAsc();
        for (OutboxEvent event : events) {
            try {
                Object payload = objectMapper.readValue(event.getPayload(), Object.class);
                DomainEvent<Object> domainEvent = new DomainEvent<>(
                        event.getId(),
                        event.getEventType(),
                        event.getCreatedAt(),
                        "outbox",
                        event.getCorrelationId(),
                        payload
                );
                kafkaTemplate.send(event.getTopic(), event.getEventKey(), domainEvent);
                event.setPublished(true);
                event.setPublishedAt(Instant.now());
                outboxRepository.save(event);
            } catch (Exception e) {
                log.error("Failed to publish outbox event {}: {}", event.getId(), e.getMessage(), e);
            }
        }
    }
}
