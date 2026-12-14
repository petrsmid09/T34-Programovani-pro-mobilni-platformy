package cz.pmp.banka;

import android.content.Intent;
import android.os.Bundle;
import android.widget.*;

public class LoginActivity extends Screen {
  @Override
  protected void onCreate(Bundle state) {
    super.onCreate(state);
    page("BŘEH   /   MOBILNÍ BANKOVNICTVÍ", "Přihlášení", true);
    card("Váš studentský účet", 22);
    EditText login = field("Přihlašovací jméno", "", 1), pass = field("Heslo", "", 129);
    button(
        "Přihlásit se",
        () -> {
          String name = login.getText().toString().trim(), password = pass.getText().toString();
          if (name.isEmpty() || password.isEmpty()) {
            alert("Vyplňte jméno i heslo.");
            return;
          }
          work(
              () -> repo.login(name, password),
              a -> {
                if (a == null) {
                  pass.setError("Chybné jméno nebo heslo.");
                  return;
                }
                startActivity(new Intent(this, BankActivity.class).putExtra("owner", a.login));
                finish();
              });
        });
    label("Školní demo   ·   student / Banka123", 14);
  }
}
