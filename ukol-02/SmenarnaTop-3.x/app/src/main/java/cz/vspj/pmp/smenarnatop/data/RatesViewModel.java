package cz.vspj.pmp.smenarnatop.data;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Holds the downloaded exchange rates for an activity and its fragments.
 * A ViewModel survives configuration changes (screen rotation), so the data is not
 * downloaded again; network calls run on a background thread (ExecutorService) and
 * the results are published to the UI through LiveData.
 */
public class RatesViewModel extends ViewModel {

    /** Result of a history request (the chart). */
    public static final class History {
        public final String code;
        public final int months;
        public final List<RatePoint> points;

        History(String code, int months, List<RatePoint> points) {
            this.code = code;
            this.months = months;
            this.points = points;
        }
    }

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private final MutableLiveData<DailyRates> daily = new MutableLiveData<>();
    private final MutableLiveData<Boolean> dailyLoading = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> dailyError = new MutableLiveData<>(false);

    private final MutableLiveData<History> history = new MutableLiveData<>();
    private final MutableLiveData<Boolean> historyLoading = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> historyError = new MutableLiveData<>(false);

    /** Currency selected for the chart (shared by the list and the chart fragment). */
    private final MutableLiveData<String> selectedCode = new MutableLiveData<>("EUR");
    private final MutableLiveData<Integer> selectedMonths = new MutableLiveData<>(1);

    public LiveData<DailyRates> getDaily() {
        return daily;
    }

    public LiveData<Boolean> isDailyLoading() {
        return dailyLoading;
    }

    public LiveData<Boolean> hasDailyError() {
        return dailyError;
    }

    public LiveData<History> getHistory() {
        return history;
    }

    public LiveData<Boolean> isHistoryLoading() {
        return historyLoading;
    }

    public LiveData<Boolean> hasHistoryError() {
        return historyError;
    }

    public LiveData<String> getSelectedCode() {
        return selectedCode;
    }

    public LiveData<Integer> getSelectedMonths() {
        return selectedMonths;
    }

    public void selectCurrency(String code) {
        if (!code.equals(selectedCode.getValue())) {
            selectedCode.setValue(code);
        }
    }

    public void selectMonths(int months) {
        Integer current = selectedMonths.getValue();
        if (current == null || current != months) {
            selectedMonths.setValue(months);
        }
    }

    /** Downloads the current rate list unless it is already loaded (or forceRefresh). */
    public void loadDaily(boolean forceRefresh) {
        if (!forceRefresh && daily.getValue() != null) {
            return;
        }
        if (Boolean.TRUE.equals(dailyLoading.getValue())) {
            return;
        }
        dailyLoading.setValue(true);
        dailyError.setValue(false);
        executor.execute(() -> {
            try {
                daily.postValue(CnbApi.fetchDaily(forceRefresh));
            } catch (IOException e) {
                dailyError.postValue(true);
            } finally {
                dailyLoading.postValue(false);
            }
        });
    }

    /** Downloads the rate history of the currency for the given number of months. */
    public void loadHistory(String code, int months) {
        History current = history.getValue();
        if (current != null && current.code.equals(code) && current.months == months) {
            return;
        }
        historyLoading.setValue(true);
        historyError.setValue(false);
        executor.execute(() -> {
            try {
                history.postValue(new History(code, months, CnbApi.fetchHistory(code, months)));
            } catch (IOException e) {
                historyError.postValue(true);
            } finally {
                historyLoading.postValue(false);
            }
        });
    }

    @Override
    protected void onCleared() {
        // The activity is finishing for good: stop the background thread.
        executor.shutdownNow();
    }
}
