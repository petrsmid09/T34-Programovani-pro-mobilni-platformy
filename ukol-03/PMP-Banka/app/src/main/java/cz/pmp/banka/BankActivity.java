package cz.pmp.banka;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.recyclerview.widget.*;
import com.google.zxing.*;
import com.google.zxing.common.BitMatrix;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

public class BankActivity extends Screen {
  private String owner, screen = "home", rawAmount = "", from = "", to = "", qrAmount = "";
  private int direction = 0;
  private Bank[] banks;
  private Account account;
  private List<Contact> contacts;
  private Payment draft;
  private EditText number, amount, vs, ss, ks, message, note, qrInput;
  private Spinner bank;
  private Button dueButton, sendButton;
  private boolean sending;
  private String exportTitle;
  private ArrayList<String> exportLines;

  @Override
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    owner = getIntent().getStringExtra("owner");
    String[] entries = getResources().getStringArray(R.array.banks);
    banks = new Bank[entries.length];
    for (int i = 0; i < entries.length; i++) banks[i] = new Bank(entries[i]);
    if (b != null) {
      screen = b.getString("screen", "home");
      draft = (Payment) b.getSerializable("draft");
      rawAmount = b.getString("amount", "");
      from = b.getString("from", "");
      to = b.getString("to", "");
      direction = b.getInt("direction");
      qrAmount = b.getString("qr", "");
      exportTitle = b.getString("title");
      exportLines = b.getStringArrayList("lines");
    }
    page("BŘEH", "Načítání účtu…", true);
    work(
        () -> repo.account(owner),
        a -> {
          if (a == null) {
            logout();
            return;
          }
          account = a;
          work(
              () -> repo.contacts(owner),
              c -> {
                contacts = c;
                restorePage();
              });
        });
  }

  private void restorePage() {
    switch (screen) {
      case "form":
        form();
        break;
      case "review":
        work(
            () -> repo.receipt(owner, draft.id),
            saved -> {
              if (saved == null) {
                review();
              } else {
                draft = saved;
                receipt();
              }
            });
        break;
      case "receipt":
        receipt();
        break;
      case "history":
        history();
        break;
      case "qr":
        qr();
        break;
      default:
        home();
    }
  }

  @Override
  protected void onSaveInstanceState(Bundle b) {
    super.onSaveInstanceState(b);
    if (screen.equals("form") && number != null) capture();
    if (screen.equals("qr") && qrInput != null) qrAmount = qrInput.getText().toString();
    b.putString("screen", screen);
    b.putSerializable("draft", draft);
    b.putString("amount", rawAmount);
    b.putString("from", from);
    b.putString("to", to);
    b.putInt("direction", direction);
    b.putString("qr", qrAmount);
    b.putString("title", exportTitle);
    b.putStringArrayList("lines", exportLines);
  }

  private void home() {
    screen = "home";
    page("BŘEH   /   OSOBNÍ BANKOVNICTVÍ", "Můj účet", true);
    TextView balance = card("", 24);
    java.util.function.Consumer<Account> show =
        a ->
            balance.setText(
                "Disponibilní zůstatek\n"
                    + Finance.money(a.balance)
                    + "\n\n"
                    + a.holder
                    + "\n"
                    + a.number
                    + "/"
                    + a.bank);
    show.accept(account);
    work(
        () -> repo.account(owner),
        a -> {
          account = a;
          show.accept(a);
        });
    button(
        "Nová platba",
        () -> {
          draft = new Payment();
          draft.id = UUID.randomUUID().toString();
          draft.owner = owner;
          draft.number = "";
          draft.party = "";
          draft.bank = banks[0].code;
          draft.due = LocalDate.now().toString();
          rawAmount = "";
          form();
        });
    button(
        "Přijmout platbu přes QR",
        () -> {
          qrAmount = "";
          qr();
        });
    button("Historie plateb", this::history);
    button("Odhlásit se", this::logout);
  }

  private void logout() {
    startActivity(new Intent(this, LoginActivity.class));
    finish();
  }

  private int bankIndex(String code) {
    for (int i = 0; i < banks.length; i++) if (banks[i].code.equals(code)) return i;
    return 0;
  }

  private String text(EditText e) {
    return e.getText().toString().trim();
  }

  private void capture() {
    draft.number = text(number);
    draft.bank = ((Bank) bank.getSelectedItem()).code;
    rawAmount = text(amount);
    draft.vs = text(vs);
    draft.ss = text(ss);
    draft.ks = text(ks);
    draft.message = text(message);
    draft.note = text(note);
    draft.party = "";
    for (Contact c : contacts)
      if (c.number.equals(draft.number) && c.bank.equals(draft.bank)) {
        draft.party = c.name;
        break;
      }
  }

  private void form() {
    screen = "form";
    page("NOVÁ PLATBA   /   1 ZE 3", "Platební údaje", true);
    button(
        "Vybrat uloženého příjemce",
        () ->
            new AlertDialog.Builder(this)
                .setTitle("Uložení příjemci")
                .setItems(
                    contacts.stream().map(Contact::toString).toArray(String[]::new),
                    (d, i) -> {
                      Contact c = contacts.get(i);
                      number.setText(c.number);
                      bank.setSelection(bankIndex(c.bank));
                    })
                .show());
    number = field("Číslo účtu včetně případného předčíslí", draft.number, 1);
    bank = spinner("Banka příjemce", banks, bankIndex(draft.bank));
    amount = field("Částka v Kč", rawAmount, 8194);
    vs = field("Variabilní symbol", draft.vs, 2);
    ss = field("Specifický symbol", draft.ss, 2);
    ks = field("Konstantní symbol", draft.ks, 2);
    message = field("Zpráva pro příjemce", draft.message, 1);
    button("Zkopírovat zprávu příjemce ↓", () -> note.setText(message.getText().toString()));
    note = field("Zpráva pro odesílatele", draft.note, 1);
    dueButton =
        button(
            "Splatnost: " + Finance.date(draft.due),
            () ->
                pick(
                    draft.due,
                    d -> {
                      draft.due = d;
                      dueButton.setText("Splatnost: " + Finance.date(d));
                    }));
    button("Pokračovat na rekapitulaci", this::validateForm);
    button("Zpět na přehled účtu", this::home);
  }

  private void validateForm() {
    capture();
    if (!draft.number.matches("([0-9]{1,6}-)?[0-9]{1,10}")
        || draft.number.matches("([0-9]+-)?0+")) {
      number.setError("Zadejte např. 19-2000145399 nebo 123456789.");
      number.requestFocus();
      return;
    }
    if (Finance.iban(draft.number, draft.bank).equals(Finance.iban(account.number, account.bank))) {
      number.setError("Zvolte jiný účet než vlastní.");
      return;
    }
    try {
      draft.amount = -Finance.amount(rawAmount);
    } catch (IllegalArgumentException ex) {
      amount.setError(ex.getMessage());
      amount.requestFocus();
      return;
    }
    if (!symbol(vs, 10) || !symbol(ss, 10) || !symbol(ks, 4)) return;
    if (draft.message.length() > 140 || draft.note.length() > 140) {
      alert("Každá zpráva může mít nejvýše 140 znaků.");
      return;
    }
    if (LocalDate.parse(draft.due).isBefore(LocalDate.now())) {
      alert("Zvolte dnešní nebo budoucí datum splatnosti.");
      return;
    }
    long cost = -draft.amount;
    work(
        () -> repo.account(owner),
        a -> {
          account = a;
          if (cost > a.balance) {
            amount.setError("Disponibilní zůstatek je " + Finance.money(a.balance));
            amount.requestFocus();
          } else review();
        });
  }

  private boolean symbol(EditText e, int max) {
    if (text(e).matches("[0-9]{0," + max + "}")) return true;
    e.setError("Zadejte nejvýše " + max + " číslic.");
    e.requestFocus();
    return false;
  }

  private void review() {
    screen = "review";
    page("NOVÁ PLATBA   /   2 ZE 3", "Rekapitulace", true);
    card(Finance.money(-draft.amount), 28);
    for (String line : Statement.details(draft).subList(1, 9)) label(line, 17);
    button(
        "Upravit údaje",
        () -> {
          if (!sending) form();
        });
    sendButton =
        button(
            "Potvrdit a odeslat",
            () -> {
              if (sending) return;
              sending = true;
              sendButton.setEnabled(false);
              Payment order = draft;
              work(
                  () -> repo.send(order),
                  p -> {
                    sending = false;
                    draft = p;
                    receipt();
                  });
            });
  }

  @Override
  void failure(Exception e) {
    sending = false;
    if (sendButton != null) sendButton.setEnabled(true);
    super.failure(e);
  }

  private void receipt() {
    screen = "receipt";
    page("NOVÁ PLATBA   /   3 ZE 3", "Platba odeslána", true);
    card(Finance.money(-draft.amount) + "\n" + draft.number + "/" + draft.bank, 24);
    label("Datum zaúčtování: " + Finance.date(draft.booked), 16);
    label("Splatnost: " + Finance.date(draft.due), 16);
    label("Číslo příkazu: " + draft.id, 14);
    button(
        "Stáhnout potvrzení v PDF",
        () -> {
          ArrayList<String> lines = new ArrayList<>();
          lines.add("Z účtu: " + account.number + "/" + account.bank);
          lines.add("Číslo příkazu: " + draft.id);
          lines.add("Zaúčtováno: " + Finance.date(draft.booked));
          lines.addAll(Statement.details(draft));
          export("Potvrzení o platbě", "potvrzeni-" + draft.id.substring(0, 8), lines);
        });
    button("Zpět na přehled účtu", this::home);
  }

  private void qr() {
    screen = "qr";
    page("BŘEH   /   PŘÍJEM PLATBY", "QR platba", true);
    label("Účet příjemce: " + account.number + "/" + account.bank, 16);
    qrInput = field("Požadovaná částka v Kč (volitelné)", qrAmount, 8194);
    ImageView image = new ImageView(this);
    image.setContentDescription("QR kód s platebními údaji");
    Runnable draw =
        () -> {
          String value = text(qrInput);
          String payload = "SPD*1.0*ACC:" + Finance.iban(account.number, account.bank);
          try {
            if (!value.isEmpty())
              payload += "*AM:" + BigDecimal.valueOf(Finance.amount(value), 2).toPlainString();
            BitMatrix matrix =
                new com.google.zxing.qrcode.QRCodeWriter()
                    .encode(payload + "*CC:CZK", BarcodeFormat.QR_CODE, 512, 512);
            int[] pixels = new int[512 * 512];
            for (int y = 0; y < 512; y++)
              for (int x = 0; x < 512; x++)
                pixels[y * 512 + x] = matrix.get(x, y) ? 0xff000000 : WHITE;
            image.setImageBitmap(Bitmap.createBitmap(pixels, 512, 512, Bitmap.Config.ARGB_8888));
            image.setVisibility(View.VISIBLE);
          } catch (IllegalArgumentException e) {
            qrInput.setError(e.getMessage());
            image.setVisibility(View.GONE);
          } catch (WriterException e) {
            alert("QR kód se nepodařilo sestavit.");
          }
        };
    qrInput.addTextChangedListener(
        new android.text.TextWatcher() {
          public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

          public void onTextChanged(CharSequence s, int start, int before, int count) {
            image.setVisibility(View.GONE);
          }

          public void afterTextChanged(android.text.Editable s) {}
        });
    button("Vytvořit QR kód", draw);
    body.addView(image, new LinearLayout.LayoutParams(-1, dp(250)));
    draw.run();
    label("Ukázkový účet pro školní projekt.", 14);
    button("Zpět na přehled účtu", this::home);
  }

  private void history() {
    screen = "history";
    boolean compact = getResources().getConfiguration().screenHeightDp < 620;
    page("BŘEH   /   POHYBY NA ÚČTU", "Historie plateb", compact);
    button(
        "Od: " + (from.isEmpty() ? "bez omezení" : Finance.date(from)),
        () ->
            pick(
                from,
                d -> {
                  if (!to.isEmpty() && d.compareTo(to) > 0) {
                    alert("Začátek období musí předcházet konci.");
                    return;
                  }
                  from = d;
                  history();
                }));
    button(
        "Do: " + (to.isEmpty() ? "bez omezení" : Finance.date(to)),
        () ->
            pick(
                to,
                d -> {
                  if (!from.isEmpty() && d.compareTo(from) < 0) {
                    alert("Konec období musí následovat po začátku.");
                    return;
                  }
                  to = d;
                  history();
                }));
    Spinner filter =
        spinner("Typ transakce", new String[] {"Všechny pohyby", "Příchozí", "Odchozí"}, direction);
    filter.setOnItemSelectedListener(
        new AdapterView.OnItemSelectedListener() {
          public void onNothingSelected(AdapterView<?> v) {}

          public void onItemSelected(AdapterView<?> v, View row, int pos, long id) {
            if (pos != direction) {
              direction = pos;
              history();
            }
          }
        });
    button(
        "Vymazat filtry",
        () -> {
          from = to = "";
          direction = 0;
          history();
        });
    TextView total = label("Načítání…", 15);
    RecyclerView list = new RecyclerView(this);
    list.setLayoutManager(new LinearLayoutManager(this));
    body.addView(
        list,
        compact
            ? new LinearLayout.LayoutParams(-1, dp(260))
            : new LinearLayout.LayoutParams(-1, 0, 1));
    String start = from.isEmpty() ? "0000" : from, end = to.isEmpty() ? "9999" : to;
    int sign = direction == 2 ? -1 : direction;
    work(
        () -> repo.history(owner, start, end, sign),
        rows -> {
          long in = 0, out = 0;
          for (Payment p : rows)
            if (p.amount > 0) in += p.amount;
            else out += p.amount;
          String totals =
              "Příchozí "
                  + Finance.money(in)
                  + "   ·   Odchozí "
                  + Finance.money(-out)
                  + "\nČistý součet: "
                  + Finance.money(in + out);
          total.setText(totals + (rows.isEmpty() ? "\nŽádné platby v tomto výběru." : ""));
          list.setAdapter(
              new HistoryAdapter(rows, p -> alert(String.join("\n", Statement.details(p)))));
          button(
              "Stáhnout výpis v PDF",
              () -> {
                ArrayList<String> lines = new ArrayList<>();
                lines.add("Účet: " + account.number + "/" + account.bank);
                lines.add(
                    "Období: "
                        + (from.isEmpty() ? "od počátku" : Finance.date(from))
                        + " – "
                        + (to.isEmpty() ? "bez omezení" : Finance.date(to)));
                lines.add("Filtr: " + filter.getSelectedItem());
                lines.addAll(Arrays.asList(totals.split("\n")));
                for (Payment p : rows) {
                  lines.add("");
                  lines.add(
                      Finance.date(p.booked) + "   " + Finance.money(p.amount) + "   " + p.party);
                  lines.add(p.number + "/" + p.bank + "   VS: " + Statement.dash(p.vs));
                  lines.add("Zpráva: " + Statement.dash(p.message));
                }
                export("Výpis plateb", "vypis", lines);
              });
        });
  }

  private void export(String title, String filename, ArrayList<String> lines) {
    exportTitle = title;
    exportLines = lines;
    startActivityForResult(
        new Intent(Intent.ACTION_CREATE_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType("application/pdf")
            .putExtra(Intent.EXTRA_TITLE, filename + ".pdf"),
        31);
  }

  @Override
  protected void onActivityResult(int request, int result, Intent data) {
    super.onActivityResult(request, result, data);
    if (request == 31
        && result == RESULT_OK
        && data != null
        && data.getData() != null
        && exportLines != null) {
      Uri uri = data.getData();
      String title = exportTitle;
      List<String> lines = exportLines;
      work(
          () -> {
            Statement.write(this, uri, title, lines);
            return true;
          },
          ok -> Toast.makeText(this, "PDF bylo uloženo.", Toast.LENGTH_SHORT).show());
    }
  }

  @Override
  public void onBackPressed() {
    if (sending) return;
    if (account == null || contacts == null) {
      super.onBackPressed();
      return;
    }
    if (screen.equals("review")) form();
    else if (screen.equals("home")) logout();
    else home();
  }
}
