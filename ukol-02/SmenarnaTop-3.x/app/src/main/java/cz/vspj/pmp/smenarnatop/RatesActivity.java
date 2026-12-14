package cz.vspj.pmp.smenarnatop;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

import cz.vspj.pmp.smenarnatop.data.RatesViewModel;
import cz.vspj.pmp.smenarnatop.ui.RatesPagerAdapter;

/**
 * Second activity: TabLayout (TabControl) with two pages (TabPages) in a ViewPager2 –
 * the current ČNB exchange rate list and the chart of the selected currency.
 * The fragments share one RatesViewModel scoped to this activity.
 */
public class RatesActivity extends AppCompatActivity {

    /** Intent extra: code of the currency selected in the converter (e.g. "EUR"). */
    public static final String EXTRA_CURRENCY = "cz.vspj.pmp.smenarnatop.EXTRA_CURRENCY";

    private static final String TAG = "SmenarnaTop";

    private ViewPager2 viewPager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "RatesActivity.onCreate");
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_rates);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.rates), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        RatesViewModel viewModel = new ViewModelProvider(this).get(RatesViewModel.class);
        // First start only: preselect the currency passed from the converter.
        if (savedInstanceState == null) {
            String code = getIntent().getStringExtra(EXTRA_CURRENCY);
            if (code != null) {
                viewModel.selectCurrency(code);
            }
        }

        ImageButton ibBack = findViewById(R.id.ibBack);
        ImageButton ibExit = findViewById(R.id.ibExitRates);
        TextView tvValidFor = findViewById(R.id.tvValidFor);
        LinearProgressIndicator progress = findViewById(R.id.progressRates);
        TabLayout tabLayout = findViewById(R.id.tabLayout);
        viewPager = findViewById(R.id.viewPager);

        // Back to the converter (the activity below in the back stack).
        ibBack.setOnClickListener(v -> finish());
        // Exit: finish this activity and all activities below it in the task.
        ibExit.setOnClickListener(v -> finishAffinity());

        viewPager.setAdapter(new RatesPagerAdapter(this));
        new TabLayoutMediator(tabLayout, viewPager, (tab, position) -> {
            if (position == RatesPagerAdapter.PAGE_LIST) {
                tab.setText(R.string.tab_rates);
                tab.setIcon(R.drawable.ic_list);
            } else {
                tab.setText(R.string.tab_chart);
                tab.setIcon(R.drawable.ic_show_chart);
            }
        }).attach();

        viewModel.getDaily().observe(this, daily -> {
            if (daily != null) {
                tvValidFor.setText(getString(R.string.rates_valid_for, Formats.date(daily.validFor)));
            }
        });
        viewModel.isDailyLoading().observe(this, loading ->
                progress.setVisibility(Boolean.TRUE.equals(loading) ? View.VISIBLE : View.GONE));
        viewModel.loadDaily(false);
    }

    @Override
    protected void onStart() {
        super.onStart();
        Log.d(TAG, "RatesActivity.onStart");
    }

    @Override
    protected void onResume() {
        super.onResume();
        Log.d(TAG, "RatesActivity.onResume");
    }

    @Override
    protected void onPause() {
        super.onPause();
        Log.d(TAG, "RatesActivity.onPause");
    }

    @Override
    protected void onStop() {
        super.onStop();
        Log.d(TAG, "RatesActivity.onStop");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "RatesActivity.onDestroy");
    }

    /** Called from the list page: switches to the chart page. */
    public void showChartPage() {
        viewPager.setCurrentItem(RatesPagerAdapter.PAGE_CHART, true);
    }
}
