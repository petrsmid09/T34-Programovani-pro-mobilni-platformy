package cz.vspj.pmp.smenarna;

import android.os.Bundle;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioGroup;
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
 * Main screen (phase 1.x): reads the amount, validates it, converts CZK <-> EUR
 * with a fixed rate according to the selected direction and shows the rounded result.
 */
public class MainActivity extends AppCompatActivity {

    /** Keys for keeping the last result across configuration changes (rotation). */
    private static final String STATE_AMOUNT = "state_amount";
    private static final String STATE_DIRECTION = "state_direction";

    private static final Locale LOCALE_CS = Locale.forLanguageTag("cs-CZ");

    private EditText etAmount;
    private RadioGroup rgDirection;
    private TextView tvResult;

    /** Last successfully converted amount (source currency), or NaN if no result is shown. */
    private double lastAmount = Double.NaN;
    private CurrencyConverter.Direction lastDirection = CurrencyConverter.Direction.CZK_TO_EUR;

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
        rgDirection = findViewById(R.id.rgDirection);
        tvResult = findViewById(R.id.tvResult);
        Button btnConvert = findViewById(R.id.btnConvert);
        TextView tvRate = findViewById(R.id.tvRate);

        tvRate.setText(getString(R.string.rate_info, formatNumber(CurrencyConverter.EUR_TO_CZK_RATE)));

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

        // Restore the result after a configuration change (e.g. screen rotation).
        if (savedInstanceState != null) {
            double savedAmount = savedInstanceState.getDouble(STATE_AMOUNT, Double.NaN);
            String savedDirection = savedInstanceState.getString(STATE_DIRECTION);
            if (!Double.isNaN(savedAmount) && savedDirection != null) {
                showResult(savedAmount, CurrencyConverter.Direction.valueOf(savedDirection));
            }
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putDouble(STATE_AMOUNT, lastAmount);
        outState.putString(STATE_DIRECTION, lastDirection.name());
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

        // 4) + 5) Selected direction, calculation and rounded output.
        etAmount.setError(null);
        showResult(amount, selectedDirection());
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

    private CurrencyConverter.Direction selectedDirection() {
        return rgDirection.getCheckedRadioButtonId() == R.id.rbEurToCzk
                ? CurrencyConverter.Direction.EUR_TO_CZK
                : CurrencyConverter.Direction.CZK_TO_EUR;
    }

    /** Shows "amount in source currency = amount in target currency", rounded to 2 decimals. */
    private void showResult(double amount, CurrencyConverter.Direction direction) {
        lastAmount = amount;
        lastDirection = direction;
        double result = CurrencyConverter.roundToTwoDecimals(
                CurrencyConverter.convert(amount, direction));

        boolean fromCzk = direction == CurrencyConverter.Direction.CZK_TO_EUR;
        String source = getString(fromCzk ? R.string.amount_czk : R.string.amount_eur,
                formatNumber(amount));
        String target = getString(fromCzk ? R.string.amount_eur : R.string.amount_czk,
                formatNumber(result));
        tvResult.setText(getString(R.string.result_currency, source, target));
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
