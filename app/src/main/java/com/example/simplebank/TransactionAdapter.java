package com.example.simplebank;

import com.example.simplebank.model.Transaction;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

// Written with the help of an AI tool (Claude, Anthropic) - see bibliography [AI-1] in the project book.
// Shows a list of operations in a RecyclerView (home screen and history screen).
public class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.ViewHolder> {

    private final List<Transaction> items;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US);

    public TransactionAdapter(List<Transaction> items) {
        this.items = items;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_transaction, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Transaction t = items.get(position);
        View view = holder.itemView;

        String title;
        if (Transaction.TRANSFER_IN.equals(t.getType())) {
            title = view.getContext().getString(R.string.type_transfer_in, t.getCounterpartEmail());
        } else if (Transaction.TRANSFER_OUT.equals(t.getType())) {
            title = view.getContext().getString(R.string.type_transfer_out, t.getCounterpartEmail());
        } else if (Transaction.LOAN.equals(t.getType())) {
            title = view.getContext().getString(R.string.type_loan);
        } else {
            title = view.getContext().getString(R.string.type_repay);
        }
        holder.tvTitle.setText(title);

        String date = dateFormat.format(new Date(t.getTimestamp()));
        if (t.getNote() != null && !t.getNote().isEmpty()) {
            date = date + " · " + t.getNote();
        }
        holder.tvDetails.setText(date);

        // Green with "+" for money in, red with "-" for money out
        int text = t.addsMoney() ? R.string.money_plus : R.string.money_minus;
        int color = t.addsMoney() ? R.color.money_in : R.color.money_out;
        holder.tvAmount.setText(view.getContext().getString(text, t.getAmount()));
        holder.tvAmount.setTextColor(ContextCompat.getColor(view.getContext(), color));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvDetails, tvAmount;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvDetails = itemView.findViewById(R.id.tvDetails);
            tvAmount = itemView.findViewById(R.id.tvAmount);
        }
    }
}
