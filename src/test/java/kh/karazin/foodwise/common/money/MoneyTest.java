package kh.karazin.foodwise.common.money;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.Currency;
import static org.assertj.core.api.Assertions.*;

class MoneyTest {
    private static final Currency UAH = Currency.getInstance("UAH");
    private static final Currency JPY = Currency.getInstance("JPY");

    @Test
    void ofMajor_converts_to_minor_using_currency_scale() {
        assertThat(Money.ofMajor(new BigDecimal("300.00"), UAH).amountMinor()).isEqualTo(30000L);
        assertThat(Money.ofMajor(new BigDecimal("0.50"), UAH).amountMinor()).isEqualTo(50L);
        assertThat(Money.ofMajor(new BigDecimal("300"), JPY).amountMinor()).isEqualTo(300L); // 0 decimal places
    }

    @Test
    void toMajor_round_trips() {
        assertThat(Money.ofMinor(30000L, UAH).toMajor()).isEqualByComparingTo("300.00");
    }

    @Test
    void rejects_negative_amount() {
        assertThatThrownBy(() -> Money.ofMinor(-1L, UAH)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void plus_same_currency_sums_minor() {
        assertThat(Money.ofMinor(30000L, UAH).plus(Money.ofMinor(500L, UAH)))
                .isEqualTo(Money.ofMinor(30500L, UAH));
    }

    @Test
    void times_multiplies_minor() {
        assertThat(Money.ofMinor(30000L, UAH).times(3)).isEqualTo(Money.ofMinor(90000L, UAH));
    }

    @Test
    void plus_different_currency_throws() {
        Money uah = Money.ofMinor(100L, UAH);
        Money jpy = Money.ofMinor(100L, JPY);
        assertThatThrownBy(() -> uah.plus(jpy)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void times_rejects_negative_quantity() {
        assertThatThrownBy(() -> Money.ofMinor(100L, UAH).times(-1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void times_overflow_throws() {
        assertThatThrownBy(() -> Money.ofMinor(Long.MAX_VALUE, UAH).times(2))
                .isInstanceOf(ArithmeticException.class);
    }

    @Test
    void plus_overflow_throws() {
        Money max = Money.ofMinor(Long.MAX_VALUE, UAH);
        assertThatThrownBy(() -> max.plus(Money.ofMinor(1L, UAH)))
                .isInstanceOf(ArithmeticException.class);
    }

    @Test
    void ofMajor_rejects_null_major() {
        assertThatThrownBy(() -> Money.ofMajor(null, UAH))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void zero_amount_is_allowed() {
        Money free = Money.ofMinor(0L, UAH);
        assertThat(free.toMajor()).isEqualByComparingTo("0.00");
        assertThat(free.times(5)).isEqualTo(Money.ofMinor(0L, UAH));
    }
}
