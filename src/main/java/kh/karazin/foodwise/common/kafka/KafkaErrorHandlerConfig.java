package kh.karazin.foodwise.common.kafka;

import com.fasterxml.jackson.core.JsonParseException;
import jakarta.validation.ValidationException;
import org.apache.kafka.common.TopicPartition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaOperations;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;
import org.springframework.kafka.support.serializer.DeserializationException;

/**
 * Shared Kafka error handler that replaces the silent {@code finally
 * { ack.acknowledge() }} anti-pattern across surprisebox / cart / order /
 * payment consumers.
 *
 * <p>Services opt in by adding {@code @Import(KafkaErrorHandlerConfig.class)}
 * on their {@code @Configuration} class and wiring the resulting
 * {@link DefaultErrorHandler} via
 * {@code factory.setCommonErrorHandler(handler)} on their
 * {@code ConcurrentKafkaListenerContainerFactory}.
 *
 * <p>Consumers must move {@code ack.acknowledge()} out of {@code finally}
 * into the success branch of the {@code try} and rethrow on exception so the
 * container hands the record back to this handler.
 *
 * <p><strong>Retry policy:</strong> 3 attempts with exponential backoff
 * 1s &rarr; 2s &rarr; 4s (capped at 10s), then publish to
 * {@code <originalTopic>.DLT} via {@link DeadLetterPublishingRecoverer}.
 *
 * <p><strong>Non-retryable</strong> (straight to DLT, no retries):
 * {@link DeserializationException}, {@link IllegalArgumentException},
 * {@link ValidationException}, {@link JsonParseException},
 * {@link NullPointerException}. Domain errors (e.g.
 * {@code FoodWiseException}) are intentionally retryable because their root
 * cause may be transient (downstream 5xx, DB pool exhaustion).
 *
 * <p>Rationale and alternatives rejected: see
 * {@code docs/decisions/0007-kafka-dlt-error-handling.md}.
 */
@Configuration
public class KafkaErrorHandlerConfig {

    private static final Logger log = LoggerFactory.getLogger(KafkaErrorHandlerConfig.class);

    private static final int MAX_RETRIES = 3;
    private static final long INITIAL_INTERVAL_MS = 1_000L;
    private static final double BACKOFF_MULTIPLIER = 2.0;
    private static final long MAX_INTERVAL_MS = 10_000L;

    @Bean
    public DefaultErrorHandler kafkaErrorHandler(KafkaOperations<String, Object> kafkaOperations) {
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
                kafkaOperations,
                (record, ex) -> new TopicPartition(record.topic() + ".DLT", record.partition()));

        ExponentialBackOffWithMaxRetries backOff = new ExponentialBackOffWithMaxRetries(MAX_RETRIES);
        backOff.setInitialInterval(INITIAL_INTERVAL_MS);
        backOff.setMultiplier(BACKOFF_MULTIPLIER);
        backOff.setMaxInterval(MAX_INTERVAL_MS);

        DefaultErrorHandler handler = new DefaultErrorHandler(recoverer, backOff);

        // Permanent failures — skip retries, straight to DLT.
        handler.addNotRetryableExceptions(
                DeserializationException.class,
                IllegalArgumentException.class,
                ValidationException.class,
                JsonParseException.class,
                NullPointerException.class);

        handler.setRetryListeners((record, ex, deliveryAttempt) ->
                log.warn("Kafka delivery attempt {} failed for topic={} partition={} offset={}: {}",
                        deliveryAttempt, record.topic(), record.partition(), record.offset(),
                        ex.getMessage()));

        return handler;
    }
}
