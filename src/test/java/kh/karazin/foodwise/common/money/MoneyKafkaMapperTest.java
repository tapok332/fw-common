package kh.karazin.foodwise.common.money;

import org.junit.jupiter.api.Test;
import org.springframework.kafka.support.JacksonMapperUtils;
import tools.jackson.databind.json.JsonMapper;

import java.util.Currency;

import static org.assertj.core.api.Assertions.assertThat;
import static org.skyscreamer.jsonassert.JSONAssert.assertEquals;

class MoneyKafkaMapperTest {

    private static final Currency UAH = Currency.getInstance("UAH");

    // Build the mapper the way the Phase 7 Kafka serde will (enhanced Jackson 3 mapper + Money module).
    private final JsonMapper mapper = JacksonMapperUtils.enhancedJsonMapper()
            .rebuild()
            .addModule(new MoneyJacksonModule())
            .build();

    @Test
    void enhanced_kafka_mapper_serializes_money_in_1b_form() throws Exception {
        assertEquals("{\"amount\":\"5.00\",\"currency\":\"UAH\"}",
                mapper.writeValueAsString(Money.ofMinor(500L, UAH)), true);
    }

    @Test
    void enhanced_kafka_mapper_round_trips_money() throws Exception {
        Money original = Money.ofMinor(30000L, UAH);
        Money result = mapper.readValue(mapper.writeValueAsString(original), Money.class);
        assertThat(result).isEqualTo(original);
    }
}
