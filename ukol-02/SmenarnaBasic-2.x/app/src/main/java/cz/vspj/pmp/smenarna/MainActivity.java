package cz.vspj.pmp.smenarna;

import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import java.text.NumberFormat;
import java.util.Locale;

/**
 * Main screen (phase 2.x): the base currency is always CZK; the user picks the foreign
 * currency in a Spinner and the direction (sell CZK / buy CZK) in a RadioGroup.
 */
public class MainActivity extends AppCompatActivity {

    /** Keys for keeping the last result across configuration changes (rotation). */
    private static final String STATE_AMOUNT = "state_amount";
    private static final String STATE_CURRENCY = "state_currency";
    private static final String STATE_DIRECTION = "state_direction";

    private static final Locale LOCALE_CS = Locale.forLanguageTag("cs-CZ");

    private EditText etAmount;
    private Spinner spCurrency;
    private RadioGroup rgDirection;
    private RadioButton rbFromCzk;
    private RadioButton rbToCzk;
    private TextView tvSymbol;
    private TextView tvRate;
    private TextView tvResult;

    private String[] currencyCodes;
    private String[] currencySymbols;

    /** Last successfully converted input, or NaN if no result is shown. */
    private double lastAmount = Double.NaN;
    private CurrencyConverter.Currency lastCurrency = CurrencyConverter.Currency.EUR;
    private CurrencyConverter.Direction lastDirection = CurrencyConverter.Direction.FROM_CZK;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        etAmount = findViewById(R.id.etAmount);
        spCurrency = findViewById(R.id.spCurrency);
        rgDirection = findViewById(R.id.rgDirection);
        rbFromCzk = findViewById(R.id.rbFromCzk);
        rbToCzk = findViewById(R.id.rbToCzk);
        tvSymbol = findViewById(R.id.tvSymbol);
        tvRate = findViewById(R.id.tvRate);
        tvResult = findViewById(R.id.tvResult);
        Button btnConvert = findViewById(R.id.btnConvert);

        currencyCodes = getResources().getStringArray(R.array.currencies);
        currencySymbols = getResources().getStringArray(R.array.currency_symbols);

        // Spinner: items from the string-array resource, connected through an ArrayAdapter.
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this, R.array.currency_names, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spCurrency.setAdapter(adapter);
        spCurrency.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                updateCurrencyUi();
                if (!Double.isNaN(lastAmount) && selectedCurrency() != lastCurrency) {
                    clearResult();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // nothing to do, a currency is always selected
            }
        });

        btnConvert.setOnClickListener(v -> convert());
        // "Done" on the keyboard starts the conversion as well.
        etAmount.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                convert();
                return true;
            }
            return false;
        });
        // Changing the direction clears an old result so it cannot be misread.
        rgDirection.setOnCheckedChangeListener((group, checkedId) -> {
            if (!Double.isNaN(lastAmount) && selectedDirection() != lastDirection) {
                clearResult();
            }
        });

        updateCurrencyUi();

        // Restore the result after a configuration change (e.g. screen rotation).
        if (savedInstanceState != null) {
            double savedAmount = savedInstanceState.getDouble(STATE_AMOUNT, Double.NaN);
            String savedCurrency = savedInstanceState.getString(STATE_CURRENCY);
            String savedDirection = savedInstanceState.getString(STATE_DIRECTION);
            if (!Double.isNaN(savedAmount) && savedCurrency != null && savedDirection != null) {
                showResult(savedAmount,
                        CurrencyConverter.Currency.valueOf(savedCurrency),
                        CurrencyConverter.Direction.valueOf(savedDirection));
            }
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putDouble(STATE_AMOUNT, lastAmount);
        outState.putString(STATE_CURRENCY, lastCurrency.name());
        outState.putString(STATE_DIRECTION, lastDirection.name());
    }

    /** Updates the header badge, the rate line and the direction labels for the selected currency. */
    private void updateCurrencyUi() {
        CurrencyConverter.Currency currency = selectedCurrency();
        String code = currencyCodes[currency.ordinal()];
        tvSymbol.setText(currencySymbols[currency.ordinal()]);
        tvSymbol.setContentDescription(getString(R.string.cd_currency_symbol, code));
        tvRate.setText(getString(R.string.rate_info, code, formatNumber(currency.czkPerUnit)));
        rbFromCzk.setText(getString(R.string.radio_from_czk, code));
        rbToCzk.setText(getString(R.string.radio_to_czk, code));
    }

    /** Button handler: read, validate, convert String -> double, calculate and display. */
    private void convert() {
        // 1) Read the text value of the field.
        String text = etAmount.getText().toString().trim();

        // 2) Empty input check.
        if (text.isEmpty()) {
            showInputError(getString(R.string.error_empty));
            return;
        }

        // 3) Conversion String -> double with NumberFormatException handling.
        Double amount = parseAmount(text);
        if (amount == null) {
            return;
        }
        if (amount <= 0) {
            showInputError(getString(R.string.error_not_positive));
            return;
        }
        if (!CurrencyConverter.isAmountValid(amount)) {
            showInputError(getString(R.string.error_too_large));
            return;
        }

        // 4) + 5) Selected currency and direction, calculation and rounded output.
        etAmount.setError(null);
        showResult(amount, selectedCurrency(), selectedDirection());
        hideKeyboard();
    }

    @Nullable
    private Double parseAmount(String text) {
        try {
            return Double.parseDouble(CurrencyConverter.normalizeNumber(text));
        } catch (NumberFormatException e) {
            showInputError(getString(R.string.error_invalid));
            return null;
        }
    }

    private CurrencyConverter.Currency selectedCurrency() {
        return CurrencyConverter.Currency.fromIndex(spCurrency.getSelectedItemPosition());
    }

    private CurrencyConverter.Direction selectedDirection() {
        return rgDirection.getCheckedRadioButtonId() == R.id.rbToCzk
                ? CurrencyConverter.Direction.TO_CZK
                : CurrencyConverter.Direction.FROM_CZK;
    }

    /** Shows "amount in source currency = amount in target currency", rounded to 2 decimals. */
    private void showResult(double amount, CurrencyConverter.Currency currency,
                            CurrencyConverter.Direction direction) {
        lastAmount = amount;
        lastCurrency = currency;
        lastDirection = direction;
        double result = CurrencyConverter.roundToTwoDecimals(
                CurrencyConverter.convert(amount, currency, direction));

        String symbol = currencySymbols[currency.ordinal()];
        String czk;
        String foreign;
        if (direction == CurrencyConverter.Direction.FROM_CZK) {
            czk = getString(R.string.amount_czk, formatNumber(amount));
            foreign = getString(R.string.amount_foreign, formatNumber(result), symbol);
            tvResult.setText(getString(R.string.result_currency, czk, foreign));
        } else {
            foreign = getString(R.string.amount_foreign, formatNumber(amount), symbol);
            czk = getString(R.string.amount_czk, formatNumber(result));
            tvResult.setText(getString(R.string.result_currency, foreign, czk));
        }
    }

    private void showInputError(String message) {
        etAmount.setError(message);
        etAmount.requestFocus();
        clearResult();
    }

    private void clearResult() {
        lastAmount = Double.NaN;
        tvResult.setText(R.string.result_placeholder);
    }

    /** Czech number format with exactly 2 decimals, e.g. 1 234,50. */
    private static String formatNumber(double value) {
        NumberFormat format = NumberFormat.getNumberInstance(LOCALE_CS);
        format.setMinimumFractionDigits(2);
        format.setMaximumFractionDigits(2);
        return format.format(value);
    }

    private void hideKeyboard() {
        WindowCompat.getInsetsController(getWindow(), tvResult)
                .hide(WindowInsetsCompat.Type.ime());
    }
}
