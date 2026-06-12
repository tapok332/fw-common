package kh.karazin.foodwise.common.money;

import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;
import java.util.Objects;

/**
 * Monetary amount in minor units (kopiykas/cents) + ISO-4217 currency.
 * The internal representation is always minor; conversion to major units happens only via {@link #toMajor()} / serde.
 */
@Embeddable
public record Money(long amountMinor, Currency currency) implements Serializable {

    public Money {
        if (amountMinor < 0) {
            throw new IllegalArgumentException("amountMinor must be >= 0, got " + amountMinor);
        }
        Objects.requireNonNull(currency, "currency");
    }

    public static Money ofMinor(long minor, Currency currency) {
        return new Money(minor, currency);
    }

    public static Money ofMajor(BigDecimal major, Currency currency) {
        Objects.requireNonNull(major, "major");
        long minor = major.movePointRight(currency.getDefaultFractionDigits())
                          .setScale(0, RoundingMode.UNNECESSARY)
                          .longValueExact();
        return new Money(minor, currency);
    }

    public BigDecimal toMajor() {
        return BigDecimal.valueOf(amountMinor).movePointLeft(currency.getDefaultFractionDigits());
    }

    public Money plus(Money other) {
        requireSameCurrency(other);
        return new Money(Math.addExact(amountMinor, other.amountMinor), currency);
    }

    public Money times(long quantity) {
        if (quantity < 0) {
            throw new IllegalArgumentException("quantity must be >= 0, got " + quantity);
        }
        return new Money(Math.multiplyExact(amountMinor, quantity), currency);
    }

    private void requireSameCurrency(Money other) {
        if (!currency.equals(other.currency)) {
            throw new IllegalArgumentException(
                    "currency mismatch: " + currency.getCurrencyCode() + " vs " + other.currency.getCurrencyCode());
        }
    }
}
