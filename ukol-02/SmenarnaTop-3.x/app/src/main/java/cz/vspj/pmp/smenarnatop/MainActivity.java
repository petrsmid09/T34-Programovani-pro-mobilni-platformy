package cz.vspj.pmp.smenarnatop;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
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
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.ArrayList;
import java.util.List;

import cz.vspj.pmp.smenarnatop.data.CnbRate;
import cz.vspj.pmp.smenarnatop.data.DailyRates;
import cz.vspj.pmp.smenarnatop.data.RatesViewModel;

/**
 * Main screen (phase 3.x): converter between CZK and any currency of the current ČNB list.
 * Image buttons open the rates activity (list + chart) or close the whole application.
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "SmenarnaTop";

    /** Keys for keeping the last result across configuration changes (rotation). */
    private static final String STATE_AMOUNT = "state_amount";
    private static final String STATE_CODE = "state_code";
    private static final String STATE_DIRECTION = "state_direction";

    private RatesViewModel viewModel;

    private EditText etAmount;
    private Spinner spCurrency;
    private RadioGroup rgDirection;
    private RadioButton rbFromCzk;
    private RadioButton rbToCzk;
    private TextView tvCode;
    private TextView tvRate;
    private TextView tvStatus;
    private TextView tvResult;
    private LinearProgressIndicator progress;
    private Button btnRetry;
    private Button btnConvert;

    /** Rates currently shown in the Spinner (same order as its items). */
    private final List<CnbRate> spinnerRates = new ArrayList<>();

    /** Last successfully converted input, or NaN if no result is shown. */
    private double lastAmount = Double.NaN;
    private String lastCode = "EUR";
    private CurrencyConverter.Direction lastDirection = CurrencyConverter.Direction.FROM_CZK;
    /** Result to show again once the rates are available after a rotation. */
    private boolean restorePending;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "MainActivity.onCreate");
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
        tvCode = findViewById(R.id.tvCode);
        tvRate = findViewById(R.id.tvRate);
        tvStatus = findViewById(R.id.tvStatus);
        tvResult = findViewById(R.id.tvResult);
        progress = findViewById(R.id.progress);
        btnRetry = findViewById(R.id.btnRetry);
        btnConvert = findViewById(R.id.btnConvert);
        ImageButton ibRefresh = findViewById(R.id.ibRefresh);
        ImageButton ibRates = findViewById(R.id.ibRates);
        ImageButton ibExit = findViewById(R.id.ibExit);
        Button btnOpenRates = findViewById(R.id.btnOpenRates);

        btnConvert.setOnClickListener(v -> convert());
        btnRetry.setOnClickListener(v -> viewModel.loadDaily(true));
        ibRefresh.setOnClickListener(v -> viewModel.loadDaily(true));
        ibRates.setOnClickListener(v -> openRates());
        btnOpenRates.setOnClickListener(v -> openRates());
        // Exit: finish this activity and all activities below it in the task.
        ibExit.setOnClickListener(v -> finishAffinity());

        etAmount.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                convert();
                return true;
            }
            return false;
        });
        rgDirection.setOnCheckedChangeListener((group, checkedId) -> {
            if (!Double.isNaN(lastAmount) && selectedDirection() != lastDirection) {
                clearResult();
            }
        });
        spCurrency.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                updateCurrencyUi();
                CnbRate rate = selectedRate();
                if (!Double.isNaN(lastAmount) && rate != null && !rate.code.equals(lastCode)) {
                    clearResult();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // nothing to do
            }
        });

        if (savedInstanceState != null) {
            lastAmount = savedInstanceState.getDouble(STATE_AMOUNT, Double.NaN);
            lastCode = savedInstanceState.getString(STATE_CODE, "EUR");
            lastDirection = CurrencyConverter.Direction.valueOf(savedInstanceState.getString(
                    STATE_DIRECTION, CurrencyConverter.Direction.FROM_CZK.name()));
            restorePending = !Double.isNaN(lastAmount);
        }

        // The ViewModel keeps the downloaded rates across rotation; observe its LiveData.
        viewModel = new ViewModelProvider(this).get(RatesViewModel.class);
        viewModel.getDaily().observe(this, this::showRates);
        viewModel.isDailyLoading().observe(this, loading ->
                progress.setVisibility(Boolean.TRUE.equals(loading) ? View.VISIBLE : View.GONE));
        viewModel.hasDailyError().observe(this, error -> {
            boolean failed = Boolean.TRUE.equals(error);
            btnRetry.setVisibility(failed ? View.VISIBLE : View.GONE);
            if (failed) {
                tvStatus.setText(R.string.error_network);
            }
        });
        tvStatus.setText(R.string.rates_loading);
        viewModel.loadDaily(false);
    }

    @Override
    protected void onStart() {
        super.onStart();
        Log.d(TAG, "MainActivity.onStart");
    }

    @Override
    protected void onResume() {
        super.onResume();
        Log.d(TAG, "MainActivity.onResume");
    }

    @Override
    protected void onPause() {
        super.onPause();
        Log.d(TAG, "MainActivity.onPause");
    }

    @Override
    protected void onStop() {
        super.onStop();
        Log.d(TAG, "MainActivity.onStop");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "MainActivity.onDestroy");
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putDouble(STATE_AMOUNT, lastAmount);
        outState.putString(STATE_CODE, lastCode);
        outState.putString(STATE_DIRECTION, lastDirection.name());
    }

    /** Fills the Spinner with all currencies of the ČNB list (keeps the current selection). */
    private void showRates(DailyRates daily) {
        if (daily == null) {
            return;
        }
        CnbRate previous = selectedRate();
        String keepCode = previous != null ? previous.code : lastCode;

        spinnerRates.clear();
        spinnerRates.addAll(daily.rates);
        List<String> labels = new ArrayList<>();
        for (CnbRate rate : spinnerRates) {
            labels.add(getString(R.string.currency_item, rate.code, rate.currencyName, rate.country));
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, labels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spCurrency.setAdapter(adapter);
        int index = daily.indexOf(keepCode);
        spCurrency.setSelection(Math.max(index, 0));

        tvStatus.setText(getString(R.string.rates_valid_for, Formats.date(daily.validFor)));
        btnConvert.setEnabled(true);
        updateCurrencyUi();

        if (restorePending) {
            restorePending = false;
            CnbRate rate = findRate(lastCode);
            if (rate != null) {
                showResult(lastAmount, rate, lastDirection);
            }
        }
    }

    private void updateCurrencyUi() {
        CnbRate rate = selectedRate();
        if (rate == null) {
            return;
        }
        tvCode.setText(rate.code);
        tvCode.setContentDescription(getString(R.string.cd_currency_code, rate.code));
        tvRate.setText(getString(R.string.rate_info,
                String.valueOf(rate.amount), rate.code, Formats.number(rate.rate, 3)));
        rbFromCzk.setText(getString(R.string.radio_from_czk, rate.code));
        rbToCzk.setText(getString(R.string.radio_to_czk, rate.code));
    }

    /** Button handler: read, validate, convert String -> double, calculate and display. */
    private void convert() {
        CnbRate rate = selectedRate();
        if (rate == null) {
            showInputError(getString(R.string.error_rates_not_loaded));
            return;
        }
        String text = etAmount.getText().toString().trim();
        if (text.isEmpty()) {
            showInputError(getString(R.string.error_empty));
            return;
        }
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
        etAmount.setError(null);
        showResult(amount, rate, selectedDirection());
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

    @Nullable
    private CnbRate selectedRate() {
        int position = spCurrency.getSelectedItemPosition();
        return position >= 0 && position < spinnerRates.size() ? spinnerRates.get(position) : null;
    }

    @Nullable
    private CnbRate findRate(String code) {
        for (CnbRate rate : spinnerRates) {
            if (rate.code.equals(code)) {
                return rate;
            }
        }
        return null;
    }

    private CurrencyConverter.Direction selectedDirection() {
        return rgDirection.getCheckedRadioButtonId() == R.id.rbToCzk
                ? CurrencyConverter.Direction.TO_CZK
                : CurrencyConverter.Direction.FROM_CZK;
    }

    private void showResult(double amount, CnbRate rate, CurrencyConverter.Direction direction) {
        lastAmount = amount;
        lastCode = rate.code;
        lastDirection = direction;
        double result = CurrencyConverter.roundToTwoDecimals(
                CurrencyConverter.convert(amount, rate.czkPerUnit(), direction));
        String czkCode = getString(R.string.currency_czk);
        if (direction == CurrencyConverter.Direction.FROM_CZK) {
            tvResult.setText(getString(R.string.result_currency,
                    getString(R.string.amount_with_code, Formats.number(amount, 2), czkCode),
                    getString(R.string.amount_with_code, Formats.number(result, 2), rate.code)));
        } else {
            tvResult.setText(getString(R.string.result_currency,
                    getString(R.string.amount_with_code, Formats.number(amount, 2), rate.code),
                    getString(R.string.amount_with_code, Formats.number(result, 2), czkCode)));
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

    /** Opens the second activity; the selected currency is passed in the Intent. */
    private void openRates() {
        Intent intent = new Intent(this, RatesActivity.class);
        CnbRate rate = selectedRate();
        if (rate != null) {
            intent.putExtra(RatesActivity.EXTRA_CURRENCY, rate.code);
        }
        startActivity(intent);
    }

    private void hideKeyboard() {
        WindowCompat.getInsetsController(getWindow(), tvResult)
                .hide(WindowInsetsCompat.Type.ime());
    }
}
