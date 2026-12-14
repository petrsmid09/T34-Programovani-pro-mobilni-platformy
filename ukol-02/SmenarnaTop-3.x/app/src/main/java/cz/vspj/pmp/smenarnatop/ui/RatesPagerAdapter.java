package cz.vspj.pmp.smenarnatop.ui;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

/** Supplies the two pages (fragments) of the ViewPager2 in the rates activity. */
public class RatesPagerAdapter extends FragmentStateAdapter {

    public static final int PAGE_LIST = 0;
    public static final int PAGE_CHART = 1;
    private static final int PAGE_COUNT = 2;

    public RatesPagerAdapter(@NonNull FragmentActivity activity) {
        super(activity);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        return position == PAGE_LIST ? new RatesListFragment() : new ChartFragment();
    }

    @Override
    public int getItemCount() {
        return PAGE_COUNT;
    }
}
