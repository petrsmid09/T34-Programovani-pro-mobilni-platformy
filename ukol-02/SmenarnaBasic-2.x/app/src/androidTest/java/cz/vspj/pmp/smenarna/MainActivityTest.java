package cz.vspj.pmp.smenarna;

import static androidx.test.espresso.Espresso.onData;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.hasErrorText;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasToString;
import static org.hamcrest.Matchers.startsWith;

import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/** Instrumented UI tests of the main screen (phase 2.x). */
@RunWith(AndroidJUnit4.class)
public class MainActivityTest {

    @Rule
    public ActivityScenarioRule<MainActivity> rule = new ActivityScenarioRule<>(MainActivity.class);

    private void selectCurrency(String code) {
        onView(withId(R.id.spCurrency)).perform(scrollTo(), click());
        onData(hasToString(startsWith(code))).perform(click());
    }

    private void convert(String amount) {
        onView(withId(R.id.etAmount)).perform(replaceText(amount), closeSoftKeyboard());
        onView(withId(R.id.btnConvert)).perform(scrollTo(), click());
    }

    @Test
    public void emptyAmount_showsError() {
        convert("");
        onView(withId(R.id.etAmount)).check(matches(hasErrorText("Vyplňte částku!")));
    }

    @Test
    public void invalidAmount_showsError() {
        convert("1,2,3");
        onView(withId(R.id.etAmount)).check(matches(hasErrorText("Zadejte platné číslo!")));
    }

    @Test
    public void defaultIsEur_fromCzk() {
        convert("1000");
        onView(withId(R.id.tvResult)).check(matches(withText(containsString("40,00 €"))));
    }

    @Test
    public void usd_fromCzk() {
        selectCurrency("USD");
        onView(withId(R.id.tvRate)).check(matches(withText(containsString("1 USD"))));
        convert("1000");
        onView(withId(R.id.tvResult)).check(matches(withText(containsString("43,48 $"))));
    }

    @Test
    public void pln_toCzk_withDecimalComma() {
        selectCurrency("PLN");
        onView(withId(R.id.rbToCzk)).perform(scrollTo(), click());
        convert("10,5");
        onView(withId(R.id.tvResult)).check(matches(withText(containsString("60,90 Kč"))));
    }

    @Test
    public void directionLabels_followSelectedCurrency() {
        selectCurrency("GBP");
        onView(withId(R.id.rbFromCzk)).check(matches(withText("Prodej CZK (CZK → GBP)")));
        onView(withId(R.id.rbToCzk)).check(matches(withText("Nákup CZK (GBP → CZK)")));
    }
}
