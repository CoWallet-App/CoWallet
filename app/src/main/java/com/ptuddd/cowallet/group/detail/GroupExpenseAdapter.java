package com.ptuddd.cowallet.group.detail;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.ptuddd.cowallet.core.model.GroupExpense;
import com.ptuddd.cowallet.core.model.UserProfile;
import com.ptuddd.cowallet.databinding.ItemGroupExpenseBinding;
import com.ptuddd.cowallet.group.list.GroupRepository;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class GroupExpenseAdapter extends RecyclerView.Adapter<GroupExpenseAdapter.ViewHolder> {

    public interface OnExpenseClickListener {
        void onExpenseClick(GroupExpense expense);
    }

    private final List<GroupExpense> items = new ArrayList<>();
    private final Map<String, UserProfile> profiles = new HashMap<>();
    private final NumberFormat vndFormat = NumberFormat.getInstance(new Locale("vi", "VN"));
    private final OnExpenseClickListener listener;

    public GroupExpenseAdapter(OnExpenseClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<GroupExpense> list, Map<String, UserProfile> profileMap) {
        items.clear();
        if (list != null) items.addAll(list);
        profiles.clear();
        if (profileMap != null) profiles.putAll(profileMap);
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
        String datePart = e.expenseDate != null && e.expenseDate.length() >= 10
                ? e.expenseDate.substring(0, 10) : "";
        holder.binding.tvExpenseMeta.setText(datePart + " • " + (e.splitType != null ? e.splitType : "EQUAL"));
        holder.binding.tvExpenseAmount.setText(vndFormat.format(e.totalAmount) + " đ");
        holder.binding.tvPaidBy.setText(GroupRepository.displayName(profiles, e.paidBy) + " ứng");

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onExpenseClick(e);
        });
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
