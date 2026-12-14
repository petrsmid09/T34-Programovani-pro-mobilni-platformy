package cz.vspj.pmp.smenarna;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Pure Java conversion logic (no Android dependencies, so it can be unit-tested locally).
 * Phase 1: fixed exchange rate CZK <-> EUR.
 */
public final class CurrencyConverter {

    /** Fixed exchange rate: 1 EUR = 25.0 CZK. */
    public static final double EUR_TO_CZK_RATE = 25.0;

    /** Upper limit for the entered amount (guards against unrealistic input). */
    public static final double MAX_AMOUNT = 1_000_000_000.0;

    /** Direction of the conversion selected in the RadioGroup. */
    public enum Direction {
        CZK_TO_EUR,
        EUR_TO_CZK
    }

    private CurrencyConverter() {
        // utility class
    }

    /**
     * Converts the amount in the given direction using the fixed rate.
     *
     * @param amount    amount in the source currency (must be positive)
     * @param direction conversion direction
     * @return amount in the target currency (not rounded)
     */
    public static double convert(double amount, Direction direction) {
        if (direction == Direction.CZK_TO_EUR) {
            return amount / EUR_TO_CZK_RATE;
        }
        return amount * EUR_TO_CZK_RATE;
    }

    /** Rounds the value to 2 decimal places (half up), as shown in the UI. */
    public static double roundToTwoDecimals(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    /** Accepts the Czech decimal comma and removes spaces, e.g. "1 250,5" -> "1250.5". */
    public static String normalizeNumber(String text) {
        return text.trim().replace(" ", "").replace("\u00A0", "").replace(',', '.');
    }

    /** True if the amount is a finite positive number not larger than {@link #MAX_AMOUNT}. */
    public static boolean isAmountValid(double amount) {
        return !Double.isNaN(amount) && !Double.isInfinite(amount)
                && amount > 0 && amount <= MAX_AMOUNT;
    }
}
