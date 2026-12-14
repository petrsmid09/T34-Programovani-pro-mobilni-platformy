package cz.vspj.pmp.smenarnatop.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import cz.vspj.pmp.smenarnatop.Formats;
import cz.vspj.pmp.smenarnatop.R;
import cz.vspj.pmp.smenarnatop.data.CnbRate;

/** RecyclerView adapter of the ČNB exchange rate list. */
public class RatesAdapter extends RecyclerView.Adapter<RatesAdapter.Holder> {

    /** Called when the user taps a row. */
    public interface OnRateClickListener {
        void onRateClick(CnbRate rate);
    }

    private final List<CnbRate> rates = new ArrayList<>();
    private final OnRateClickListener listener;

    public RatesAdapter(OnRateClickListener listener) {
        this.listener = listener;
    }

    public void submit(List<CnbRate> newRates) {
        int oldSize = rates.size();
        rates.clear();
        notifyItemRangeRemoved(0, oldSize);
        rates.addAll(newRates);
        notifyItemRangeInserted(0, rates.size());
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_rate, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        CnbRate rate = rates.get(position);
        View item = holder.itemView;
        holder.code.setText(rate.code);
        holder.name.setText(item.getContext().getString(
                R.string.country_currency, rate.country, rate.currencyName));
        holder.rate.setText(item.getContext().getString(
                R.string.rate_value, Formats.number(rate.rate, 3)));
        holder.per.setText(item.getContext().getString(
                R.string.rate_per, String.valueOf(rate.amount), rate.code));
        item.setOnClickListener(v -> listener.onRateClick(rate));
    }

    @Override
    public int getItemCount() {
        return rates.size();
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final TextView code;
        final TextView name;
        final TextView rate;
        final TextView per;

        Holder(@NonNull View itemView) {
            super(itemView);
            code = itemView.findViewById(R.id.tvItemCode);
            name = itemView.findViewById(R.id.tvItemName);
            rate = itemView.findViewById(R.id.tvItemRate);
            per = itemView.findViewById(R.id.tvItemPer);
        }
    }
}
