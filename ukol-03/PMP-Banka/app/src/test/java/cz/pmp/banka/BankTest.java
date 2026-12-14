package cz.pmp.banka;

import static org.junit.Assert.*;

import android.content.Context;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.SQLiteMode;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
public class BankTest {
  @Test
  public void demoAccountTransferAndHistory() throws Exception {
    Repository.io.submit(this::checkTransfer).get();
  }

  private void checkTransfer() {
    Context ctx = RuntimeEnvironment.getApplication();
    Repository r = Repository.get(ctx);
    assertNull(r.login("student", "chyba"));
    Account a = r.login("student", "Banka123");
    assertNotNull(a);
    assertEquals(2458000, a.balance);
    assertEquals(3, r.contacts(a.login).size());
    Payment p = new Payment();
    p.id = UUID.randomUUID().toString();
    p.owner = a.login;
    p.number = "123456789";
    p.bank = "0800";
    p.party = "Test";
    p.amount = -12550;
    p.due = LocalDate.now().toString();
    r.send(p);
    r.send(p);
    assertEquals(2445450, r.account(a.login).balance);
    assertEquals(1, r.history(a.login, p.due, p.due, -1).size());
    assertTrue(r.history(a.login, p.due, p.due, 1).isEmpty());
    assertEquals(4, r.history(a.login, "0000", "9999", 0).size());
    p.id = UUID.randomUUID().toString();
    p.amount = -2500000;
    assertThrows(IllegalArgumentException.class, () -> r.send(p));
    assertEquals(2445450, r.account(a.login).balance);
    assertEquals(4, r.history(a.login, "0000", "9999", 0).size());
  }

  @Test
  public void moneyAndIban() {
    assertEquals(12550, Finance.amount("125,50"));
    for (String invalid : new String[] {"", "-1", "0", "2,123", "1e4"})
      assertThrows(IllegalArgumentException.class, () -> Finance.amount(invalid));
    assertEquals("CZ6508000000192000145399", Finance.iban("19-2000145399", "0800"));
  }
}
