package cz.vspj.pmp.smenarnatop.data;

/** One row of the ČNB exchange rate list (e.g. "Japonsko, jen, 100 JPY = 14,210 CZK"). */
public final class CnbRate {

    public final String code;
    public final String country;
    public final String currencyName;
    /** Number of units the rate is quoted for (1, 100 or 1000). */
    public final int amount;
    /** CZK for {@link #amount} units. */
    public final double rate;

    public CnbRate(String code, String country, String currencyName, int amount, double rate) {
        this.code = code;
        this.country = country;
        this.currencyName = currencyName;
        this.amount = amount;
        this.rate = rate;
    }

    /** CZK for one unit of the currency. */
    public double czkPerUnit() {
        return rate / amount;
    }
}
