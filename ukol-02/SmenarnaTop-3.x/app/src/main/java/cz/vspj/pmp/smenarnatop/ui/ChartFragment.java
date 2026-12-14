package cz.vspj.pmp.smenarnatop.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.github.mikephil.charting.highlight.Highlight;
import com.github.mikephil.charting.listener.OnChartValueSelectedListener;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.ArrayList;
import java.util.List;

import cz.vspj.pmp.smenarnatop.CurrencyConverter;
import cz.vspj.pmp.smenarnatop.Formats;
import cz.vspj.pmp.smenarnatop.R;
import cz.vspj.pmp.smenarnatop.data.CnbRate;
import cz.vspj.pmp.smenarnatop.data.DailyRates;
import cz.vspj.pmp.smenarnatop.data.RatePoint;
import cz.vspj.pmp.smenarnatop.data.RatesViewModel;

/** Second tab page: line chart (MPAndroidChart) of the selected currency's ČNB rate. */
public class ChartFragment extends Fragment {

    private RatesViewModel viewModel;

    private Spinner spCurrency;
    private ChipGroup chipPeriod;
    private TextView tvTitle;
    private TextView tvStats;
    private TextView tvPoint;
    private LineChart chart;
    private LinearProgressIndicator progress;
    private Button btnRetry;

    private final List<String> spinnerCodes = new ArrayList<>();
    /** Points currently drawn in the chart (index = x value). */
    private List<RatePoint> shownPoints = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_chart, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(RatesViewModel.class);

        spCurrency = view.findViewById(R.id.spChartCurrency);
        chipPeriod = view.findViewById(R.id.chipPeriod);
        tvTitle = view.findViewById(R.id.tvChartTitle);
        tvStats = view.findViewById(R.id.tvChartStats);
        tvPoint = view.findViewById(R.id.tvChartPoint);
        chart = view.findViewById(R.id.lineChart);
        progress = view.findViewById(R.id.progressChart);
        btnRetry = view.findViewById(R.id.btnRetryChart);

        setupChart();

        spCurrency.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View v, int position, long id) {
                if (position < spinnerCodes.size()) {
                    viewModel.selectCurrency(spinnerCodes.get(position));
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // nothing to do
            }
        });
        chipPeriod.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                return;
            }
            int checked = checkedIds.get(0);
            int months = checked == R.id.chip6m ? 6 : checked == R.id.chip3m ? 3 : 1;
            viewModel.selectMonths(months);
        });
        btnRetry.setOnClickListener(v -> {
            String code = viewModel.getSelectedCode().getValue();
            Integer months = viewModel.getSelectedMonths().getValue();
            if (code != null && months != null) {
                viewModel.loadHistory(code, months);
            }
        });

        viewModel.getDaily().observe(getViewLifecycleOwner(), this::fillSpinner);
        viewModel.getSelectedCode().observe(getViewLifecycleOwner(), code -> {
            selectSpinnerItem(code);
            requestHistory();
        });
        viewModel.getSelectedMonths().observe(getViewLifecycleOwner(), months -> {
            int chipId = months == 6 ? R.id.chip6m : months == 3 ? R.id.chip3m : R.id.chip1m;
            if (chipPeriod.getCheckedChipId() != chipId) {
                chipPeriod.check(chipId);
            }
            requestHistory();
        });
        viewModel.getHistory().observe(getViewLifecycleOwner(), this::showHistory);
        viewModel.isHistoryLoading().observe(getViewLifecycleOwner(), loading ->
                progress.setVisibility(Boolean.TRUE.equals(loading) ? View.VISIBLE : View.GONE));
        viewModel.hasHistoryError().observe(getViewLifecycleOwner(), error -> {
            boolean failed = Boolean.TRUE.equals(error);
            btnRetry.setVisibility(failed ? View.VISIBLE : View.GONE);
            if (failed) {
                tvStats.setText(R.string.error_network);
            }
        });
    }

    private void requestHistory() {
        String code = viewModel.getSelectedCode().getValue();
        Integer months = viewModel.getSelectedMonths().getValue();
        if (code != null && months != null) {
            tvStats.setText(R.string.chart_loading);
            viewModel.loadHistory(code, months);
        }
    }

    private void fillSpinner(DailyRates daily) {
        if (daily == null) {
            return;
        }
        spinnerCodes.clear();
        List<String> labels = new ArrayList<>();
        for (CnbRate rate : daily.rates) {
            spinnerCodes.add(rate.code);
            labels.add(getString(R.string.currency_item, rate.code, rate.currencyName, rate.country));
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                requireContext(), android.R.layout.simple_spinner_item, labels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spCurrency.setAdapter(adapter);
        selectSpinnerItem(viewModel.getSelectedCode().getValue());
    }

    private void selectSpinnerItem(@Nullable String code) {
        int index = code == null ? -1 : spinnerCodes.indexOf(code);
        if (index >= 0 && spCurrency.getSelectedItemPosition() != index) {
            spCurrency.setSelection(index);
        }
    }

    /** Static chart styling: colors follow the light/dark theme. */
    private void setupChart() {
        int textColor = MaterialColors.getColor(chart, com.google.android.material.R.attr.colorOnSurface);
        int gridColor = MaterialColors.getColor(chart, com.google.android.material.R.attr.colorOutlineVariant);

        chart.getDescription().setEnabled(false);
        chart.setNoDataText(getString(R.string.chart_loading));
        chart.setNoDataTextColor(textColor);
        chart.setPinchZoom(true);
        chart.getAxisRight().setEnabled(false);
        chart.getAxisLeft().setTextColor(textColor);
        chart.getAxisLeft().setGridColor(gridColor);
        chart.getLegend().setTextColor(textColor);

        XAxis xAxis = chart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setTextColor(textColor);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        xAxis.setLabelCount(5);
        xAxis.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                int index = Math.round(value);
                return index >= 0 && index < shownPoints.size()
                        ? Formats.shortDate(shownPoints.get(index).date) : "";
            }
        });

        chart.setOnChartValueSelectedListener(new OnChartValueSelectedListener() {
            @Override
            public void onValueSelected(Entry e, Highlight h) {
                int index = Math.round(e.getX());
                if (index >= 0 && index < shownPoints.size()) {
                    RatePoint point = shownPoints.get(index);
                    tvPoint.setText(getString(R.string.chart_point,
                            Formats.date(point.date), Formats.number(point.rate, 3)));
                }
            }

            @Override
            public void onNothingSelected() {
                tvPoint.setText(R.string.chart_hint);
            }
        });
    }

    private void showHistory(@Nullable RatesViewModel.History history) {
        String code = viewModel.getSelectedCode().getValue();
        Integer months = viewModel.getSelectedMonths().getValue();
        // Ignore an older result if the user has already changed the selection.
        if (history == null || !history.code.equals(code) || months == null || history.months != months) {
            return;
        }
        shownPoints = history.points;
        tvPoint.setText(R.string.chart_hint);
        if (shownPoints.isEmpty()) {
            chart.clear();
            tvTitle.setText(null);
            tvStats.setText(R.string.chart_empty);
            return;
        }

        int amount = shownPoints.get(0).amount;
        double min = Double.MAX_VALUE;
        double max = -Double.MAX_VALUE;
        List<Entry> entries = new ArrayList<>();
        for (int i = 0; i < shownPoints.size(); i++) {
            double rate = shownPoints.get(i).rate;
            min = Math.min(min, rate);
            max = Math.max(max, rate);
            entries.add(new Entry(i, (float) rate));
        }
        double first = shownPoints.get(0).rate;
        double last = shownPoints.get(shownPoints.size() - 1).rate;
        double change = CurrencyConverter.percentChange(first, last);

        tvTitle.setText(getString(R.string.chart_title, history.code, String.valueOf(amount)));
        tvStats.setText(getString(R.string.chart_stats,
                Formats.number(min, 3), Formats.number(max, 3), Formats.signed(change, 2)));
        tvStats.setTextColor(ContextCompat.getColor(requireContext(),
                change >= 0 ? R.color.trend_up : R.color.trend_down));

        int lineColor = ContextCompat.getColor(requireContext(), R.color.chart_line);
        LineDataSet dataSet = new LineDataSet(entries, getString(R.string.chart_legend, history.code));
        dataSet.setColor(lineColor);
        dataSet.setLineWidth(2.5f);
        dataSet.setDrawCircles(false);
        dataSet.setDrawValues(false);
        dataSet.setDrawFilled(true);
        dataSet.setFillColor(lineColor);
        dataSet.setFillAlpha(60);
        dataSet.setHighLightColor(ContextCompat.getColor(requireContext(), R.color.brand_accent));
        dataSet.setMode(LineDataSet.Mode.HORIZONTAL_BEZIER);

        chart.setData(new LineData(dataSet));
        chart.fitScreen();
        chart.animateX(600);
        chart.invalidate();
    }
}
