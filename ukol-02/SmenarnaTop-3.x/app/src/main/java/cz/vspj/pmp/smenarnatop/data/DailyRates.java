package cz.vspj.pmp.smenarnatop.data;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

/** The whole ČNB exchange rate list valid for one day. */
public final class DailyRates {

    public final LocalDate validFor;
    public final List<CnbRate> rates;

    public DailyRates(LocalDate validFor, List<CnbRate> rates) {
        this.validFor = validFor;
        this.rates = Collections.unmodifiableList(rates);
    }

    /** Position of the currency in {@link #rates}, or -1 if it is not in the list. */
    public int indexOf(String code) {
        for (int i = 0; i < rates.size(); i++) {
            if (rates.get(i).code.equals(code)) {
                return i;
            }
        }
        return -1;
    }
}
