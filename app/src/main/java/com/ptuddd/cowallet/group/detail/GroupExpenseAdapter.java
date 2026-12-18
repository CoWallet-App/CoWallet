package com.ptuddd.cowallet.group.detail;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.ptuddd.cowallet.core.model.GroupExpense;
import com.ptuddd.cowallet.databinding.ItemGroupExpenseBinding;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class GroupExpenseAdapter extends RecyclerView.Adapter<GroupExpenseAdapter.ViewHolder> {

    private final List<GroupExpense> items = new ArrayList<>();
    private final NumberFormat vndFormat = NumberFormat.getInstance(new Locale("vi", "VN"));

    public void submitList(List<GroupExpense> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemGroupExpenseBinding binding = ItemGroupExpenseBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        GroupExpense e = items.get(position);
        holder.binding.tvExpenseTitle.setText(e.title);
        holder.binding.tvExpenseMeta.setText(e.splitType != null ? e.splitType : "EQUAL");
        holder.binding.tvExpenseAmount.setText(vndFormat.format(e.totalAmount) + " đ");
        String payerShort = e.paidBy != null && e.paidBy.length() > 6 ? e.paidBy.substring(0, 6) : e.paidBy;
        holder.binding.tvPaidBy.setText(payerShort + " ứng");
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemGroupExpenseBinding binding;

        ViewHolder(ItemGroupExpenseBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
