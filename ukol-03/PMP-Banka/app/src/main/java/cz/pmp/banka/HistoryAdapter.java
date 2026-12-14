package cz.pmp.banka;

import android.view.*;
import android.widget.*;
import androidx.recyclerview.widget.RecyclerView;
import java.util.*;
import java.util.function.Consumer;

final class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.Row> {
  private final List<Payment> items;
  private final Consumer<Payment> click;

  HistoryAdapter(List<Payment> items, Consumer<Payment> click) {
    this.items = items;
    this.click = click;
  }

  static class Row extends RecyclerView.ViewHolder {
    final TextView label;

    Row(TextView label) {
      super(label);
      this.label = label;
    }
  }

  public Row onCreateViewHolder(ViewGroup parent, int type) {
    TextView v = new TextView(parent.getContext());
    int pad = (int) (12 * parent.getResources().getDisplayMetrics().density);
    v.setTextSize(16);
    v.setPadding(pad, pad, pad, pad);
    v.setLayoutParams(new RecyclerView.LayoutParams(-1, -2));
    return new Row(v);
  }

  public void onBindViewHolder(Row row, int index) {
    Payment p = items.get(index);
    row.label.setTextColor(p.amount > 0 ? Screen.GREEN : Screen.INK);
    row.label.setText(
        (p.amount > 0 ? "+" : "")
            + Finance.money(p.amount)
            + "   ·   "
            + Finance.date(p.booked)
            + "\n"
            + (p.party.isEmpty() ? p.number + "/" + p.bank : p.party));
    row.itemView.setOnClickListener(v -> click.accept(p));
  }

  public int getItemCount() {
    return items.size();
  }
}
