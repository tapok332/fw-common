package kh.karazin.foodwise.common.money;

import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonGenerator;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.ValueSerializer;
import tools.jackson.databind.module.SimpleModule;

import java.math.BigDecimal;
import java.util.Currency;

public class MoneyJacksonModule extends SimpleModule {

    public MoneyJacksonModule() {
        addSerializer(Money.class, new ValueSerializer<Money>() {
            @Override
            public void serialize(Money m, JsonGenerator gen, SerializationContext ctx) throws JacksonException {
                gen.writeStartObject();
                gen.writeStringProperty("amount",
                        m.toMajor().setScale(m.currency().getDefaultFractionDigits()).toPlainString());
                gen.writeStringProperty("currency", m.currency().getCurrencyCode());
                gen.writeEndObject();
            }
        });
        addDeserializer(Money.class, new ValueDeserializer<Money>() {
            @Override
            public Money deserialize(JsonParser parser, DeserializationContext ctx) throws JacksonException {
                JsonNode node = parser.objectReadContext().readTree(parser);
                Currency currency = Currency.getInstance(node.get("currency").asText());
                return Money.ofMajor(new BigDecimal(node.get("amount").asText()), currency);
            }
        });
    }
}
