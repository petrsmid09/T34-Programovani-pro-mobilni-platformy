package cz.pmp.banka;

import java.math.*;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

final class Finance {
  static long amount(String text) {
    String normalized = text.trim().replace(',', '.');
    if (!normalized.matches("[0-9]{1,12}([.][0-9]{1,2})?"))
      throw new IllegalArgumentException("Zadejte částku s nejvýše dvěma desetinnými místy.");
    long cents = new BigDecimal(normalized).movePointRight(2).longValueExact();
    if (cents <= 0) throw new IllegalArgumentException("Částka musí být větší než nula.");
    return cents;
  }

  static String money(long cents) {
    return NumberFormat.getCurrencyInstance(Locale.forLanguageTag("cs-CZ"))
        .format(BigDecimal.valueOf(cents, 2));
  }

  static String date(String iso) {
    return LocalDate.parse(iso).format(DateTimeFormatter.ofPattern("d. M. yyyy"));
  }

  static String iban(String number, String bank) {
    String[] parts = number.split("-");
    String bban =
        bank
            + String.format(
                Locale.ROOT,
                "%06d%010d",
                parts.length == 2 ? Long.parseLong(parts[0]) : 0,
                Long.parseLong(parts[parts.length - 1]));
    int check = 98 - new BigInteger(bban + "123500").mod(BigInteger.valueOf(97)).intValue();
    return String.format(Locale.ROOT, "CZ%02d%s", check, bban);
  }
}
