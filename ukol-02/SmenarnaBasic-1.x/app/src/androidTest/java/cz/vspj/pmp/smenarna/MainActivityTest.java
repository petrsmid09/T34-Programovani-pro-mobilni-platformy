package cz.vspj.pmp.smenarna;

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

import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/** Instrumented UI tests of the main screen (phase 1.x). */
@RunWith(AndroidJUnit4.class)
public class MainActivityTest {

    @Rule
    public ActivityScenarioRule<MainActivity> rule = new ActivityScenarioRule<>(MainActivity.class);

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
    public void zeroAmount_showsError() {
        convert("0");
        onView(withId(R.id.etAmount)).check(matches(hasErrorText("Částka musí být větší než 0!")));
    }

    @Test
    public void czkToEur_isDefaultDirection() {
        convert("1000");
        onView(withId(R.id.tvResult)).check(matches(withText(containsString("40,00 €"))));
    }

    @Test
    public void eurToCzk_withDecimalComma() {
        onView(withId(R.id.rbEurToCzk)).perform(click());
        convert("10,5");
        onView(withId(R.id.tvResult)).check(matches(withText(containsString("262,50 Kč"))));
    }
}
