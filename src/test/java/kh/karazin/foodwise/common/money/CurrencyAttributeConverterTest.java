package kh.karazin.foodwise.common.money;

import org.junit.jupiter.api.Test;
import java.util.Currency;
import static org.assertj.core.api.Assertions.assertThat;

class CurrencyAttributeConverterTest {
    private final CurrencyAttributeConverter c = new CurrencyAttributeConverter();

    @Test
    void to_column_writes_iso_code() {
        assertThat(c.convertToDatabaseColumn(Currency.getInstance("UAH"))).isEqualTo("UAH");
    }
    @Test
    void from_column_reads_currency() {
        assertThat(c.convertToEntityAttribute("UAH")).isEqualTo(Currency.getInstance("UAH"));
    }
    @Test
    void handles_null() {
        assertThat(c.convertToDatabaseColumn(null)).isNull();
        assertThat(c.convertToEntityAttribute(null)).isNull();
    }
}
