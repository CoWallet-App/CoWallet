package com.ptuddd.cowallet.transaction.list;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.ptuddd.cowallet.R;
import com.ptuddd.cowallet.databinding.ItemTransactionBinding;
import com.ptuddd.cowallet.transaction.data.M2FormatUtils;
import com.ptuddd.cowallet.transaction.data.M2Transaction;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.ViewHolder> {

    public interface OnTransactionClickListener {
        void onClick(M2Transaction transaction);
    }

    private final List<M2Transaction> items = new ArrayList<>();
    private final OnTransactionClickListener listener;

    public TransactionAdapter(OnTransactionClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<M2Transaction> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemTransactionBinding binding = ItemTransactionBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemTransactionBinding binding;

        ViewHolder(ItemTransactionBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(M2Transaction tx) {
            Context ctx = binding.getRoot().getContext();
            String categoryName = tx.getCategoryName();
            String initial = categoryName.substring(0, 1).toUpperCase(new Locale("vi", "VN"));
            binding.tvBadge.setText(initial);

            GradientDrawable badgeBg = new GradientDrawable();
            badgeBg.setShape(GradientDrawable.OVAL);
            badgeBg.setColor(M2FormatUtils.safeParseColor(
                    tx.getCategoryColor(), ContextCompat.getColor(ctx, R.color.m2_primary)));
            binding.tvBadge.setBackground(badgeBg);

            binding.tvTitle.setText(categoryName);
            String note = (tx.note != null && !tx.note.trim().isEmpty()) ? " • " + tx.note.trim() : "";
            binding.tvSubtitle.setText(tx.getWalletName() + note);

            Date date = M2FormatUtils.parseIso(tx.transactionDate);
            binding.tvDate.setText(M2FormatUtils.formatDisplayDateTime(date));

            binding.tvAmount.setText(M2FormatUtils.formatSignedVnd(tx.amount, tx.type));
            int amountColor = "INCOME".equals(tx.type)
                    ? ContextCompat.getColor(ctx, R.color.m2_income)
                    : ContextCompat.getColor(ctx, R.color.m2_expense);
            binding.tvAmount.setTextColor(amountColor);

            binding.getRoot().setOnClickListener(v -> {
                if (listener != null) {
                    listener.onClick(tx);
                }
            });
        }
    }
}
