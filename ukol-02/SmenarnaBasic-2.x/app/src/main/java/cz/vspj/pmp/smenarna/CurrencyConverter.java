package cz.vspj.pmp.smenarna;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Pure Java conversion logic (no Android dependencies, so it can be unit-tested locally).
 * Phase 2: the base currency is always CZK, the foreign currency is selected in a Spinner.
 */
public final class CurrencyConverter {

    /** Upper limit for the entered amount (guards against unrealistic input). */
    public static final double MAX_AMOUNT = 1_000_000_000.0;

    /**
     * Supported foreign currencies with fixed indicative rates (CZK for 1 unit).
     * The order must match the string-arrays in res/values/arrays.xml.
     */
    public enum Currency {
        EUR(25.00),
        USD(23.00),
        GBP(29.00),
        PLN(5.80);

        /** How many CZK one unit of this currency costs. */
        public final double czkPerUnit;

        Currency(double czkPerUnit) {
            this.czkPerUnit = czkPerUnit;
        }

        /** Currency for the Spinner position (falls back to EUR for an invalid index). */
        public static Currency fromIndex(int index) {
            Currency[] values = values();
            return index >= 0 && index < values.length ? values[index] : EUR;
        }
    }

    /** Is the entered amount in CZK (sell CZK) or in the foreign currency (buy CZK)? */
    public enum Direction {
        /** Amount is in CZK: CZK -> foreign currency. */
        FROM_CZK,
        /** Amount is in the foreign currency: foreign currency -> CZK. */
        TO_CZK
    }

    private CurrencyConverter() {
        // utility class
    }

    /**
     * Converts the amount between CZK and the given foreign currency.
     *
     * @param amount    amount in the source currency (must be positive)
     * @param currency  selected foreign currency
     * @param direction conversion direction
     * @return amount in the target currency (not rounded)
     */
    public static double convert(double amount, Currency currency, Direction direction) {
        if (direction == Direction.FROM_CZK) {
            return amount / currency.czkPerUnit;
        }
        return amount * currency.czkPerUnit;
    }

    /** Rounds the value to 2 decimal places (half up), as shown in the UI. */
    public static double roundToTwoDecimals(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    /** Accepts the Czech decimal comma and removes spaces, e.g. "1 250,5" -> "1250.5". */
    public static String normalizeNumber(String text) {
        return text.trim().replace(" ", "").replace(" ", "").replace(',', '.');
    }

    /** True if the amount is a finite positive number not larger than {@link #MAX_AMOUNT}. */
    public static boolean isAmountValid(double amount) {
        return !Double.isNaN(amount) && !Double.isInfinite(amount)
                && amount > 0 && amount <= MAX_AMOUNT;
    }
}
