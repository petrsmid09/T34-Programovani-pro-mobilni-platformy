package cz.pmp.banka;

import android.app.*;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.cardview.widget.CardView;
import java.time.LocalDate;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

abstract class Screen extends Activity {
  static final int INK = 0xff173930, GREEN = 0xff006953, PAPER = 0xfff4f7f2, WHITE = 0xffffffff;
  LinearLayout body;
  Repository repo;
  int generation;

  @Override
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    repo = Repository.get(this);
  }

  int dp(int n) {
    return Math.round(getResources().getDisplayMetrics().density * n);
  }

  void page(String section, String title, boolean scroll) {
    generation++;
    body = new LinearLayout(this);
    body.setOrientation(LinearLayout.VERTICAL);
    body.setPadding(dp(20), dp(22), dp(20), dp(24));
    body.setBackgroundColor(PAPER);
    if (scroll) {
      ScrollView sv = new ScrollView(this);
      sv.setFillViewport(true);
      sv.addView(body);
      setContentView(sv);
    } else setContentView(body);
    label(section, 13);
    TextView h = label(title, 30);
    h.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
    h.setPadding(0, dp(4), 0, dp(16));
  }

  TextView label(String value, int size) {
    TextView v = new TextView(this);
    v.setTextColor(INK);
    v.setTextSize(size);
    v.setText(value);
    body.addView(v);
    return v;
  }

  TextView card(String value, int size) {
    CardView c = new CardView(this);
    c.setRadius(dp(14));
    c.setCardBackgroundColor(INK);
    c.setCardElevation(dp(1));
    TextView t = new TextView(this);
    t.setPadding(dp(18), dp(18), dp(18), dp(18));
    t.setTextColor(WHITE);
    t.setTextSize(size);
    t.setText(value);
    c.addView(t);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.bottomMargin = dp(12);
    body.addView(c, lp);
    return t;
  }

  Button button(String value, Runnable run) {
    Button b = new Button(this);
    b.setAllCaps(false);
    b.setText(value);
    b.setTextColor(WHITE);
    b.setBackgroundTintList(ColorStateList.valueOf(GREEN));
    b.setOnClickListener(v -> run.run());
    body.addView(b);
    return b;
  }

  EditText field(String name, String value, int type) {
    TextView caption = label(name, 14);
    caption.setPadding(0, dp(8), 0, 0);
    EditText e = new EditText(this);
    e.setId(View.generateViewId());
    caption.setLabelFor(e.getId());
    e.setSingleLine(true);
    e.setInputType(type);
    if (type
        == (android.text.InputType.TYPE_CLASS_NUMBER
            | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL)) {
      e.setKeyListener(android.text.method.DigitsKeyListener.getInstance("0123456789.,-"));
      e.setRawInputType(type);
    }
    e.setText(value);
    body.addView(e);
    return e;
  }

  Spinner spinner(String name, Object[] values, int index) {
    TextView caption = label(name, 14);
    Spinner s = new Spinner(this);
    s.setId(View.generateViewId());
    caption.setLabelFor(s.getId());
    ArrayAdapter<Object> a = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, values);
    a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
    s.setAdapter(a);
    s.setSelection(index);
    body.addView(s, new LinearLayout.LayoutParams(-1, dp(48)));
    return s;
  }

  void pick(String iso, Consumer<String> done) {
    LocalDate d = iso.isEmpty() ? LocalDate.now() : LocalDate.parse(iso);
    new DatePickerDialog(
            this,
            (v, y, m, day) -> done.accept(LocalDate.of(y, m + 1, day).toString()),
            d.getYear(),
            d.getMonthValue() - 1,
            d.getDayOfMonth())
        .show();
  }

  <T> void work(Callable<T> task, Consumer<T> success) {
    int token = generation;
    Repository.io.execute(
        () -> {
          try {
            T result = task.call();
            runOnUiThread(
                () -> {
                  if (live(token)) success.accept(result);
                });
          } catch (Exception e) {
            runOnUiThread(
                () -> {
                  if (live(token)) failure(e);
                });
          }
        });
  }

  boolean live(int token) {
    return !isDestroyed() && !isFinishing() && generation == token;
  }

  void failure(Exception e) {
    alert(
        e instanceof IllegalArgumentException
            ? e.getMessage()
            : "Operaci se nepodařilo dokončit. Zkuste to znovu.");
  }

  void alert(String text) {
    new AlertDialog.Builder(this).setMessage(text).setPositiveButton("Rozumím", null).show();
  }
}
