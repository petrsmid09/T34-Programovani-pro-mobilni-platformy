package cz.vspj.pmp.smenarna;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import cz.vspj.pmp.smenarna.CurrencyConverter.Currency;
import cz.vspj.pmp.smenarna.CurrencyConverter.Direction;

import org.junit.Test;

/** Local unit tests of the conversion logic (phase 2.x). */
public class CurrencyConverterTest {

    private static final double DELTA = 1e-9;

    @Test
    public void fromCzk_dividesByRate() {
        assertEquals(40.0, CurrencyConverter.convert(1000, Currency.EUR, Direction.FROM_CZK), DELTA);
        assertEquals(100.0, CurrencyConverter.convert(2300, Currency.USD, Direction.FROM_CZK), DELTA);
        assertEquals(10.0, CurrencyConverter.convert(290, Currency.GBP, Direction.FROM_CZK), DELTA);
        assertEquals(100.0, CurrencyConverter.convert(580, Currency.PLN, Direction.FROM_CZK), DELTA);
    }

    @Test
    public void toCzk_multipliesByRate() {
        assertEquals(250.0, CurrencyConverter.convert(10, Currency.EUR, Direction.TO_CZK), DELTA);
        assertEquals(23.0, CurrencyConverter.convert(1, Currency.USD, Direction.TO_CZK), DELTA);
        assertEquals(58.0, CurrencyConverter.convert(10, Currency.PLN, Direction.TO_CZK), DELTA);
    }

    @Test
    public void conversionThereAndBack_returnsOriginal() {
        for (Currency currency : Currency.values()) {
            double foreign = CurrencyConverter.convert(1234.5, currency, Direction.FROM_CZK);
            assertEquals(1234.5, CurrencyConverter.convert(foreign, currency, Direction.TO_CZK), 1e-6);
        }
    }

    @Test
    public void currencyOrder_matchesSpinnerItems() {
        assertEquals(Currency.EUR, Currency.fromIndex(0));
        assertEquals(Currency.USD, Currency.fromIndex(1));
        assertEquals(Currency.GBP, Currency.fromIndex(2));
        assertEquals(Currency.PLN, Currency.fromIndex(3));
        assertEquals(Currency.EUR, Currency.fromIndex(-1));
        assertEquals(Currency.EUR, Currency.fromIndex(99));
    }

    @Test
    public void rounding_twoDecimalsHalfUp() {
        assertEquals(43.48, CurrencyConverter.roundToTwoDecimals(1000 / 23.0), DELTA);
        assertEquals(2.68, CurrencyConverter.roundToTwoDecimals(2.675), DELTA);
    }

    @Test
    public void normalizeNumber_acceptsCommaAndSpaces() {
        assertEquals("1250.5", CurrencyConverter.normalizeNumber(" 1 250,5 "));
        assertEquals("1250.5", CurrencyConverter.normalizeNumber("1 250,5"));
        assertEquals("10.25", CurrencyConverter.normalizeNumber("10.25"));
    }

    @Test(expected = NumberFormatException.class)
    public void invalidText_throwsNumberFormatException() {
        Double.parseDouble(CurrencyConverter.normalizeNumber("1,2,3"));
    }

    @Test
    public void amountValidation() {
        assertTrue(CurrencyConverter.isAmountValid(0.01));
        assertTrue(CurrencyConverter.isAmountValid(CurrencyConverter.MAX_AMOUNT));
        assertFalse(CurrencyConverter.isAmountValid(0));
        assertFalse(CurrencyConverter.isAmountValid(-5));
        assertFalse(CurrencyConverter.isAmountValid(CurrencyConverter.MAX_AMOUNT + 1));
        assertFalse(CurrencyConverter.isAmountValid(Double.NaN));
    }
}
