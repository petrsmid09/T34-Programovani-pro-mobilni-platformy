package cz.vspj.pmp.smenarnatop;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Czech formatting of numbers and dates used across the app. */
public final class Formats {

    public static final Locale LOCALE_CS = Locale.forLanguageTag("cs-CZ");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d. M. yyyy", LOCALE_CS);
    private static final DateTimeFormatter DATE_SHORT = DateTimeFormatter.ofPattern("d. M.", LOCALE_CS);

    private Formats() {
        // utility class
    }

    /** Number with exactly {@code decimals} decimal places, e.g. 1 234,50. */
    public static String number(double value, int decimals) {
        NumberFormat format = NumberFormat.getNumberInstance(LOCALE_CS);
        format.setMinimumFractionDigits(decimals);
        format.setMaximumFractionDigits(decimals);
        return format.format(value);
    }

    /** Signed number, e.g. +1,25 or −0,40. */
    public static String signed(double value, int decimals) {
        String text = number(Math.abs(value), decimals);
        return (value >= 0 ? "+" : "−") + text;
    }

    public static String date(LocalDate date) {
        return date == null ? "" : DATE.format(date);
    }

    public static String shortDate(LocalDate date) {
        return DATE_SHORT.format(date);
    }
}
