package cz.pmp.banka;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

import android.content.Intent;
import android.os.Looper;
import android.view.View;
import android.widget.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.SQLiteMode;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
public class FlowTest {
  private void settle() throws Exception {
    for (int i = 0; i < 4; i++) {
      Repository.io.submit(() -> {}).get(10, TimeUnit.SECONDS);
      shadowOf(Looper.getMainLooper()).idle();
    }
  }

  private void click(Screen activity, String title) {
    for (int i = 0; i < activity.body.getChildCount(); i++) {
      View v = activity.body.getChildAt(i);
      if (v instanceof Button && title.contentEquals(((Button) v).getText())) {
        v.performClick();
        return;
      }
    }
    fail("Missing button: " + title);
  }

  private List<EditText> fields(Screen activity) {
    List<EditText> result = new ArrayList<>();
    for (int i = 0; i < activity.body.getChildCount(); i++) {
      View v = activity.body.getChildAt(i);
      if (v instanceof EditText) result.add((EditText) v);
    }
    return result;
  }

  @Test
  public void loginEditReviewSendAndExport() throws Exception {
    LoginActivity login = Robolectric.buildActivity(LoginActivity.class).setup().get();
    fields(login).get(0).setText("student");
    fields(login).get(1).setText("Banka123");
    click(login, "Přihlásit se");
    settle();
    Intent intent = shadowOf(login).getNextStartedActivity();
    assertEquals("student", intent.getStringExtra("owner"));
    BankActivity bank = Robolectric.buildActivity(BankActivity.class, intent).setup().get();
    settle();
    click(bank, "Nová platba");
    List<EditText> form = fields(bank);
    form.get(0).setText("123456789");
    form.get(1).setText("125,50");
    form.get(5).setText("Knihy");
    click(bank, "Zkopírovat zprávu příjemce ↓");
    assertEquals("Knihy", form.get(6).getText().toString());
    click(bank, "Pokračovat na rekapitulaci");
    settle();
    click(bank, "Upravit údaje");
    assertEquals("125,50", fields(bank).get(1).getText().toString());
    click(bank, "Pokračovat na rekapitulaci");
    settle();
    click(bank, "Potvrdit a odeslat");
    settle();
    click(bank, "Stáhnout potvrzení v PDF");
    assertEquals(
        Intent.ACTION_CREATE_DOCUMENT, shadowOf(bank).getNextStartedActivity().getAction());
    click(bank, "Zpět na přehled účtu");
    settle();
    click(bank, "Historie plateb");
    settle();
    click(bank, "Stáhnout výpis v PDF");
    assertEquals("application/pdf", shadowOf(bank).getNextStartedActivity().getType());
  }
}
