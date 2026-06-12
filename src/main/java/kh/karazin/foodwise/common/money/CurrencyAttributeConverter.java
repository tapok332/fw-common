package kh.karazin.foodwise.common.money;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.Currency;

@Converter(autoApply = true)
public class CurrencyAttributeConverter implements AttributeConverter<Currency, String> {
    @Override
    public String convertToDatabaseColumn(Currency c) {
        return c == null ? null : c.getCurrencyCode();
    }

    @Override
    public Currency convertToEntityAttribute(String s) {
        return s == null ? null : Currency.getInstance(s);
    }
}
