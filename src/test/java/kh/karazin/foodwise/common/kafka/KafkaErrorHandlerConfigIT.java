package kh.karazin.foodwise.common.kafka;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.TestPropertySource;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies the shared {@link KafkaErrorHandlerConfig} actually retries a
 * failing record and routes it to the {@code <topic>.DLT} after exhaustion.
 *
 * <p>Representative for the cross-cutting Kafka reliability fix applied to
 * surprisebox / cart / order / payment consumers.
 */
@SpringBootTest(classes = KafkaErrorHandlerConfigIT.TestApp.class)
@EmbeddedKafka(partitions = 1, topics = {
        KafkaErrorHandlerConfigIT.TEST_TOPIC,
        KafkaErrorHandlerConfigIT.TEST_TOPIC + ".DLT"
})
@TestPropertySource(properties = "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}")
class KafkaErrorHandlerConfigIT {

    static final String TEST_TOPIC = "kafka-error-handler-it-topic";

    static final AtomicInteger handlerInvocations = new AtomicInteger();
    static final CountDownLatch dltLatch = new CountDownLatch(1);
    static volatile String dltPayload;

    @Autowired
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Test
    void poisonMessage_goesToDLT_afterExhaustedRetries() throws InterruptedException {
        // Given
        handlerInvocations.set(0);

        // When
        kafkaTemplate.send(TEST_TOPIC, "key-1", "poison-payload");

        // Then — wait for retries (1s + 2s + 4s = ~7s) + DLT publish + DLT consume
        boolean reachedDlt = dltLatch.await(30, TimeUnit.SECONDS);

        assertThat(reachedDlt)
                .as("Poison message must reach <topic>.DLT after retries exhausted")
                .isTrue();
        assertThat(handlerInvocations.get())
                .as("Handler must be invoked at least 4 times: 1 initial + 3 retries")
                .isGreaterThanOrEqualTo(4);
        assertThat(dltPayload)
                .as("DLT payload must equal the original message body")
                .isEqualTo("poison-payload");
    }

    // ----------------------------------------------------------------------
    // Test slice
    // ----------------------------------------------------------------------

    @Configuration
    @EnableKafka
    @Import(KafkaErrorHandlerConfig.class)
    static class TestApp {

        @Bean
        ProducerFactory<String, Object> producerFactory(EmbeddedKafkaBroker broker) {
            Map<String, Object> props = KafkaTestUtils.producerProps(broker);
            props.put("key.serializer", StringSerializer.class);
            props.put("value.serializer", StringSerializer.class);
            return new DefaultKafkaProducerFactory<>(props);
        }

        /**
         * Single template typed as {@code <String, Object>} satisfies both the
         * test's send call and the error handler's {@code KafkaOperations<String, Object>}
         * dependency.
         */
        @Bean
        KafkaTemplate<String, Object> kafkaTemplate(ProducerFactory<String, Object> pf) {
            return new KafkaTemplate<>(pf);
        }

        @Bean
        ConsumerFactory<String, String> consumerFactory(EmbeddedKafkaBroker broker) {
            Map<String, Object> props = new HashMap<>(KafkaTestUtils.consumerProps(broker, "it-group", false));
            props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
            props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
            props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
            return new DefaultKafkaConsumerFactory<>(props);
        }

        @Bean
        ConcurrentKafkaListenerContainerFactory<String, String> kafkaListenerContainerFactory(
                @Qualifier("consumerFactory") ConsumerFactory<String, String> cf,
                CommonErrorHandler errorHandler) {
            var factory = new ConcurrentKafkaListenerContainerFactory<String, String>();
            factory.setConsumerFactory(cf);
            factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.RECORD);
            factory.setCommonErrorHandler(errorHandler);
            return factory;
        }

        @Bean
        ConsumerFactory<String, String> dltConsumerFactory(EmbeddedKafkaBroker broker) {
            Map<String, Object> props = new HashMap<>(KafkaTestUtils.consumerProps(broker, "dlt-group", false));
            props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
            props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
            props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
            return new DefaultKafkaConsumerFactory<>(props);
        }

        @Bean
        ConcurrentKafkaListenerContainerFactory<String, String> dltListenerContainerFactory(
                @Qualifier("dltConsumerFactory") ConsumerFactory<String, String> dltConsumerFactory) {
            var factory = new ConcurrentKafkaListenerContainerFactory<String, String>();
            factory.setConsumerFactory(dltConsumerFactory);
            return factory;
        }

        @Bean
        PoisonConsumer poisonConsumer() {
            return new PoisonConsumer();
        }

        @Bean
        DltCapturingListener dltCapturingListener() {
            return new DltCapturingListener();
        }
    }

    /**
     * Always fails — meant to trip the error handler.
     */
    static class PoisonConsumer {
        @KafkaListener(topics = TEST_TOPIC,
                groupId = "it-group",
                containerFactory = "kafkaListenerContainerFactory")
        public void handle(ConsumerRecord<String, String> record) {
            handlerInvocations.incrementAndGet();
            throw new IllegalStateException("intentional failure for " + record.value());
        }
    }

    /**
     * Captures DLT delivery so the test can assert reachability.
     */
    static class DltCapturingListener {
        @KafkaListener(topics = TEST_TOPIC + ".DLT",
                groupId = "dlt-group",
                containerFactory = "dltListenerContainerFactory")
        public void onDlt(ConsumerRecord<String, String> record) {
            dltPayload = record.value();
            dltLatch.countDown();
        }
    }
}
