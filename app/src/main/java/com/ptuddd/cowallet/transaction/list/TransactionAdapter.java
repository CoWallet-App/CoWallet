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
import com.ptuddd.cowallet.databinding.ItemTransactionHeaderBinding;
import com.ptuddd.cowallet.transaction.data.M2FormatUtils;
import com.ptuddd.cowallet.transaction.data.M2Transaction;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class TransactionAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_HEADER = 0;
    private static final int TYPE_ITEM = 1;

    public interface OnTransactionClickListener {
        void onClick(M2Transaction transaction);
    }

    private static class Row {
        final int type;
        final String headerTitle;
        final double headerNet;
        final M2Transaction transaction;

        Row(String headerTitle, double headerNet) {
            this.type = TYPE_HEADER;
            this.headerTitle = headerTitle;
            this.headerNet = headerNet;
            this.transaction = null;
        }

        Row(M2Transaction transaction) {
            this.type = TYPE_ITEM;
            this.headerTitle = null;
            this.headerNet = 0;
            this.transaction = transaction;
        }
    }

    private final List<Row> rows = new ArrayList<>();
    private final OnTransactionClickListener listener;
    private boolean groupedByDate = false;

    public TransactionAdapter(OnTransactionClickListener listener) {
        this.listener = listener;
    }

    public void setGroupedByDate(boolean groupedByDate) {
        this.groupedByDate = groupedByDate;
    }

    public void submitList(List<M2Transaction> newItems) {
        rows.clear();
        if (newItems != null && !newItems.isEmpty()) {
            if (!groupedByDate) {
                for (M2Transaction tx : newItems) {
                    rows.add(new Row(tx));
                }
            } else {
                Calendar todayCal = Calendar.getInstance();
                String todayKey = M2FormatUtils.toDateKey(todayCal.getTime());
                todayCal.add(Calendar.DAY_OF_YEAR, -1);
                String yesterdayKey = M2FormatUtils.toDateKey(todayCal.getTime());

                Map<String, List<M2Transaction>> grouped = new LinkedHashMap<>();
                for (M2Transaction tx : newItems) {
                    Date d = M2FormatUtils.parseIso(tx.transactionDate);
                    String key = M2FormatUtils.toDateKey(d);
                    grouped.computeIfAbsent(key, k -> new ArrayList<>()).add(tx);
                }

                for (Map.Entry<String, List<M2Transaction>> entry : grouped.entrySet()) {
                    List<M2Transaction> dayList = entry.getValue();
                    Date firstDate = M2FormatUtils.parseIso(dayList.get(0).transactionDate);
                    String displayDate = M2FormatUtils.formatDisplayDate(firstDate);
                    String title;
                    if (entry.getKey().equals(todayKey)) {
                        title = "Hôm nay — " + displayDate;
                    } else if (entry.getKey().equals(yesterdayKey)) {
                        title = "Hôm qua — " + displayDate;
                    } else {
                        title = displayDate;
                    }

                    double net = 0;
                    for (M2Transaction tx : dayList) {
                        if ("INCOME".equals(tx.type)) {
                            net += tx.amount;
                        } else {
                            net -= tx.amount;
                        }
                    }

                    rows.add(new Row(title, net));
                    for (M2Transaction tx : dayList) {
                        rows.add(new Row(tx));
                    }
                }
            }
        }
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return rows.get(position).type;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_HEADER) {
            return new HeaderViewHolder(ItemTransactionHeaderBinding.inflate(inflater, parent, false));
        }
        return new ItemViewHolder(ItemTransactionBinding.inflate(inflater, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Row row = rows.get(position);
        if (holder instanceof HeaderViewHolder) {
            ((HeaderViewHolder) holder).bind(row);
        } else if (holder instanceof ItemViewHolder && row.transaction != null) {
            ((ItemViewHolder) holder).bind(row.transaction);
        }
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    static class HeaderViewHolder extends RecyclerView.ViewHolder {
        private final ItemTransactionHeaderBinding binding;

        HeaderViewHolder(ItemTransactionHeaderBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Row row) {
            Context ctx = binding.getRoot().getContext();
            binding.tvDateHeader.setText(row.headerTitle);
            String prefix = row.headerNet >= 0 ? "+" : "-";
            binding.tvDateTotal.setText("Tổng: " + prefix + M2FormatUtils.formatVnd(Math.abs(row.headerNet)));
            binding.tvDateTotal.setTextColor(ContextCompat.getColor(
                    ctx,
                    row.headerNet >= 0 ? R.color.m2_income : R.color.m2_expense
            ));
        }
    }

    class ItemViewHolder extends RecyclerView.ViewHolder {
        private final ItemTransactionBinding binding;

        ItemViewHolder(ItemTransactionBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(M2Transaction tx) {
            Context ctx = binding.getRoot().getContext();
            String categoryName = tx.getCategoryName();
            String safeName = (categoryName != null && !categoryName.trim().isEmpty()) ? categoryName.trim() : "K";
            String initial = safeName.substring(0, 1).toUpperCase(new Locale("vi", "VN"));
            binding.tvBadge.setText(initial);

            GradientDrawable badgeBg = new GradientDrawable();
            badgeBg.setShape(GradientDrawable.OVAL);
            badgeBg.setColor(M2FormatUtils.safeParseColor(
                    tx.getCategoryColor(), ContextCompat.getColor(ctx, R.color.m2_primary)));
            binding.tvBadge.setBackground(badgeBg);

            binding.tvTitle.setText(safeName);
            String note = (tx.note != null && !tx.note.trim().isEmpty()) ? " • " + tx.note.trim() : "";
            binding.tvSubtitle.setText(tx.getWalletName() + note);

            Date date = M2FormatUtils.parseIso(tx.transactionDate);
            binding.tvDate.setText(groupedByDate
                    ? M2FormatUtils.formatDisplayTime(date)
                    : M2FormatUtils.formatDisplayDateTime(date));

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
