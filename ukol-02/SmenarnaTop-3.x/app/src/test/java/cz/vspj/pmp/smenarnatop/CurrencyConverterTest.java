package cz.vspj.pmp.smenarnatop;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.LocalDate;
import java.util.Collections;

import cz.vspj.pmp.smenarnatop.CurrencyConverter.Direction;
import cz.vspj.pmp.smenarnatop.data.CnbRate;
import cz.vspj.pmp.smenarnatop.data.DailyRates;

/** Local unit tests of the conversion logic and formatting (phase 3.x). */
public class CurrencyConverterTest {

    private static final double DELTA = 1e-9;

    @Test
    public void rateFor100Units_isConvertedPerUnit() {
        CnbRate jpy = new CnbRate("JPY", "Japonsko", "jen", 100, 14.5);
        assertEquals(0.145, jpy.czkPerUnit(), DELTA);
        assertEquals(1000.0, CurrencyConverter.convert(145, jpy.czkPerUnit(), Direction.FROM_CZK), 1e-6);
    }

    @Test
    public void fromCzkAndToCzk() {
        assertEquals(40.0, CurrencyConverter.convert(1000, 25.0, Direction.FROM_CZK), DELTA);
        assertEquals(250.0, CurrencyConverter.convert(10, 25.0, Direction.TO_CZK), DELTA);
    }

    @Test
    public void rounding_twoDecimalsHalfUp() {
        assertEquals(41.07, CurrencyConverter.roundToTwoDecimals(1000 / 24.35), DELTA);
        assertEquals(2.68, CurrencyConverter.roundToTwoDecimals(2.675), DELTA);
    }

    @Test
    public void percentChange() {
        assertEquals(2.5, CurrencyConverter.percentChange(24.0, 24.6), 1e-6);
        assertEquals(-1.0, CurrencyConverter.percentChange(25.0, 24.75), 1e-6);
    }

    @Test
    public void normalizeAndValidate() {
        assertEquals("1250.5", CurrencyConverter.normalizeNumber(" 1 250,5 "));
        assertTrue(CurrencyConverter.isAmountValid(0.01));
        assertFalse(CurrencyConverter.isAmountValid(0));
        assertFalse(CurrencyConverter.isAmountValid(Double.NaN));
    }

    @Test
    public void dailyRates_indexOf() {
        DailyRates daily = new DailyRates(LocalDate.of(2026, 12, 11),
                Collections.singletonList(new CnbRate("EUR", "EMU", "euro", 1, 24.35)));
        assertEquals(0, daily.indexOf("EUR"));
        assertEquals(-1, daily.indexOf("USD"));
    }

    @Test
    public void czechFormatting() {
        assertEquals("11. 12. 2026", Formats.date(LocalDate.of(2026, 12, 11)));
        assertEquals("1. 2.", Formats.shortDate(LocalDate.of(2026, 2, 1)));
        assertEquals("24,350", Formats.number(24.35, 3));
        assertEquals("+2,50", Formats.signed(2.5, 2));
        assertEquals("−1,00", Formats.signed(-1.0, 2));
    }
}
