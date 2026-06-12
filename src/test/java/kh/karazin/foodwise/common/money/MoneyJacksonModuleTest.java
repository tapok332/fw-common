package kh.karazin.foodwise.common.money;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;
import java.util.Currency;
import static org.assertj.core.api.Assertions.assertThat;
import static org.skyscreamer.jsonassert.JSONAssert.assertEquals;

class MoneyJacksonModuleTest {
    private final ObjectMapper mapper = JsonMapper.builder()
            .addModule(new MoneyJacksonModule())
            .build();
    private static final Currency UAH = Currency.getInstance("UAH");

    @Test
    void serializes_to_major_string_plus_currency() throws Exception {
        String json = mapper.writeValueAsString(Money.ofMinor(30000L, UAH));
        assertEquals("{\"amount\":\"300.00\",\"currency\":\"UAH\"}", json, true);
    }

    @Test
    void deserializes_major_string_back_to_minor() throws Exception {
        Money m = mapper.readValue("{\"amount\":\"300.00\",\"currency\":\"UAH\"}", Money.class);
        assertThat(m).isEqualTo(Money.ofMinor(30000L, UAH));
    }

    @Test
    void round_trips() throws Exception {
        Money original = Money.ofMinor(12345L, UAH);
        Money result = mapper.readValue(mapper.writeValueAsString(original), Money.class);
        assertThat(result).isEqualTo(original);
    }
}
