package cz.vspj.pmp.smenarnatop;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.hasErrorText;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;

import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/** Instrumented UI tests: input checks and navigation between the two activities. */
@RunWith(AndroidJUnit4.class)
public class NavigationTest {

    @Rule
    public ActivityScenarioRule<MainActivity> rule = new ActivityScenarioRule<>(MainActivity.class);

    @Test
    public void ratesButton_opensActivityWithTabs() {
        onView(withId(R.id.ibRates)).perform(click());
        onView(withId(R.id.tabLayout)).check(matches(isDisplayed()));
        onView(withText(R.string.tab_rates)).check(matches(isDisplayed()));
        onView(withText(R.string.tab_chart)).check(matches(isDisplayed()));
    }

    @Test
    public void backButton_returnsToConverter() {
        onView(withId(R.id.ibRates)).perform(click());
        onView(withId(R.id.ibBack)).perform(click());
        onView(withId(R.id.btnConvert)).check(matches(isDisplayed()));
    }

    @Test
    public void invalidAmount_showsError() {
        onView(withId(R.id.etAmount)).perform(replaceText("1,2,3"), closeSoftKeyboard());
        onView(withId(R.id.btnConvert)).perform(scrollTo(), click());
        onView(withId(R.id.etAmount)).check(matches(hasErrorText("Zadejte platné číslo!")));
    }
}
