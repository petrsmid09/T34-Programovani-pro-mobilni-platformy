package cz.vspj.pmp.smenarnatop;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Pure Java conversion logic (no Android dependencies, so it can be unit-tested locally).
 * Phase 3: the rate (CZK for one unit) comes from the ČNB exchange rate list.
 */
public final class CurrencyConverter {

    /** Upper limit for the entered amount (guards against unrealistic input). */
    public static final double MAX_AMOUNT = 1_000_000_000.0;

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
     * @param amount     amount in the source currency (must be positive)
     * @param czkPerUnit CZK for one unit of the foreign currency (ČNB rate / amount)
     * @param direction  conversion direction
     * @return amount in the target currency (not rounded)
     */
    public static double convert(double amount, double czkPerUnit, Direction direction) {
        if (direction == Direction.FROM_CZK) {
            return amount / czkPerUnit;
        }
        return amount * czkPerUnit;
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

    /** Percentage change between the first and the last value, e.g. 24.0 -> 24.6 = +2.5 %. */
    public static double percentChange(double first, double last) {
        return (last - first) / first * 100.0;
    }
}
