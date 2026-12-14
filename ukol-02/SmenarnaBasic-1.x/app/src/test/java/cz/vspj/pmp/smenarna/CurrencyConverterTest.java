package cz.vspj.pmp.smenarna;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Local unit tests of the conversion logic (phase 1.x). */
public class CurrencyConverterTest {

    private static final double DELTA = 1e-9;

    @Test
    public void czkToEur_usesFixedRate() {
        assertEquals(40.0, CurrencyConverter.convert(1000, CurrencyConverter.Direction.CZK_TO_EUR), DELTA);
    }

    @Test
    public void eurToCzk_usesFixedRate() {
        assertEquals(250.0, CurrencyConverter.convert(10, CurrencyConverter.Direction.EUR_TO_CZK), DELTA);
    }

    @Test
    public void conversionThereAndBack_returnsOriginal() {
        double eur = CurrencyConverter.convert(1234.5, CurrencyConverter.Direction.CZK_TO_EUR);
        assertEquals(1234.5, CurrencyConverter.convert(eur, CurrencyConverter.Direction.EUR_TO_CZK), 1e-6);
    }

    @Test
    public void rounding_twoDecimalsHalfUp() {
        assertEquals(0.04, CurrencyConverter.roundToTwoDecimals(1 / 25.0), DELTA);
        assertEquals(3.33, CurrencyConverter.roundToTwoDecimals(83.33 / 25.0), DELTA);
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
