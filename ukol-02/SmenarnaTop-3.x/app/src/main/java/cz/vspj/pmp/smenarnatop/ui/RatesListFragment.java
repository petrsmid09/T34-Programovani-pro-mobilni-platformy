package cz.vspj.pmp.smenarnatop.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import cz.vspj.pmp.smenarnatop.R;
import cz.vspj.pmp.smenarnatop.RatesActivity;
import cz.vspj.pmp.smenarnatop.data.RatesViewModel;

/** First tab page: the current ČNB exchange rate list. Tapping a row opens its chart. */
public class RatesListFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_rates_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // Shared with the activity and the chart page.
        RatesViewModel viewModel = new ViewModelProvider(requireActivity()).get(RatesViewModel.class);

        RecyclerView rvRates = view.findViewById(R.id.rvRates);
        View errorBox = view.findViewById(R.id.errorBox);
        Button btnRetry = view.findViewById(R.id.btnRetryList);

        RatesAdapter adapter = new RatesAdapter(rate -> {
            viewModel.selectCurrency(rate.code);
            ((RatesActivity) requireActivity()).showChartPage();
        });
        rvRates.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvRates.addItemDecoration(new DividerItemDecoration(requireContext(), DividerItemDecoration.VERTICAL));
        rvRates.setAdapter(adapter);

        btnRetry.setOnClickListener(v -> viewModel.loadDaily(true));
        viewModel.getDaily().observe(getViewLifecycleOwner(), daily -> {
            if (daily != null) {
                adapter.submit(daily.rates);
            }
        });
        viewModel.hasDailyError().observe(getViewLifecycleOwner(), error ->
                errorBox.setVisibility(Boolean.TRUE.equals(error) ? View.VISIBLE : View.GONE));
    }
}
