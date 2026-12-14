package cz.vspj.pmp.smenarnatop.data;

import java.time.LocalDate;

/** One point of the rate history (date + CZK for {@code amount} units). */
public final class RatePoint {

    public final LocalDate date;
    public final double rate;
    public final int amount;

    public RatePoint(LocalDate date, double rate, int amount) {
        this.date = date;
        this.rate = rate;
        this.amount = amount;
    }
}
