package kh.karazin.foodwise.common.kafka;

import kh.karazin.foodwise.common.event.DomainEvent;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.support.serializer.JsonDeserializer;

import java.util.HashMap;
import java.util.Map;

/**
 * Base Kafka consumer config with manual commit.
 *
 * <p>The {@link JsonDeserializer} is configured to ignore producer-supplied
 * {@code __TypeId__} headers and always deserialize into {@link DomainEvent}.
 * This decouples consumers from producer-side type metadata and lets each
 * listener decide concrete payload type via {@code objectMapper.convertValue}.
 */
public abstract class KafkaConsumerConfig {

    protected abstract String getBootstrapServers();

    protected abstract String getGroupId();

    @SuppressWarnings({"rawtypes", "unchecked", "removal"})
    protected ConsumerFactory<String, Object> consumerFactory() {
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, getBootstrapServers());
        props.put(ConsumerConfig.GROUP_ID_CONFIG, getGroupId());
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);

        // Force every record on every topic to deserialize into DomainEvent regardless of
        // the producer-supplied __TypeId__ header. Each listener method then narrows the
        // payload via objectMapper.convertValue(event.payload(), ConcreteType.class).
        JsonDeserializer jsonDeserializer = new JsonDeserializer<>(DomainEvent.class);
        jsonDeserializer.addTrustedPackages(
                "kh.karazin.foodwise.common.event",
                "kh.karazin.foodwise.common.event.payload",
                "kh.karazin.foodwise.*"
        );
        jsonDeserializer.setUseTypeHeaders(false);

        return new DefaultKafkaConsumerFactory<>(
                props,
                new StringDeserializer(),
                jsonDeserializer
        );
    }

    protected ConcurrentKafkaListenerContainerFactory<String, Object> kafkaListenerContainerFactory() {
        var factory = new ConcurrentKafkaListenerContainerFactory<String, Object>();
        factory.setConsumerFactory(consumerFactory());
        factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.MANUAL_IMMEDIATE);
        factory.setConcurrency(3);
        return factory;
    }
}
