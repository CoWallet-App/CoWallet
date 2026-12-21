package com.ptuddd.cowallet.group.list;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.ptuddd.cowallet.R;
import com.ptuddd.cowallet.core.model.Group;
import com.ptuddd.cowallet.databinding.ItemGroupCardBinding;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class GroupAdapter extends RecyclerView.Adapter<GroupAdapter.ViewHolder> {

    public interface OnGroupClickListener {
        void onGroupClick(Group group);
    }

    private final List<Group> items = new ArrayList<>();
    private final Map<String, Integer> memberCounts = new HashMap<>();
    private final Map<String, Long> myNetBalances = new HashMap<>();
    private final NumberFormat vndFormat = NumberFormat.getInstance(new Locale("vi", "VN"));
    private final OnGroupClickListener listener;

    public GroupAdapter(OnGroupClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<Group> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    public void updateGroupStats(String groupId, int memberCount, long myNet) {
        memberCounts.put(groupId, memberCount);
        myNetBalances.put(groupId, myNet);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemGroupCardBinding binding = ItemGroupCardBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Group g = items.get(position);
        holder.binding.tvGroupName.setText(g.name);

        Integer count = memberCounts.get(g.id);
        String meta = (count != null ? count + " thành viên • " : "")
                + "Mã mời: " + (g.inviteCode != null ? g.inviteCode : "------");
        holder.binding.tvGroupMeta.setText(meta);

        long net = myNetBalances.getOrDefault(g.id, 0L);
        if (net > 0) {
            holder.binding.tvGroupBalanceStatus.setText("Bạn được nhận: +" + vndFormat.format(net) + " đ");
            holder.binding.tvGroupBalanceStatus.setTextColor(
                    ContextCompat.getColor(holder.itemView.getContext(), R.color.cw_income));
        } else if (net < 0) {
            holder.binding.tvGroupBalanceStatus.setText("Bạn nợ: -" + vndFormat.format(-net) + " đ");
            holder.binding.tvGroupBalanceStatus.setTextColor(
                    ContextCompat.getColor(holder.itemView.getContext(), R.color.cw_expense));
        } else {
            holder.binding.tvGroupBalanceStatus.setText("Đã thanh toán xong (0 đ)");
            holder.binding.tvGroupBalanceStatus.setTextColor(
                    ContextCompat.getColor(holder.itemView.getContext(), R.color.cw_text_secondary));
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onGroupClick(g);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemGroupCardBinding binding;

        ViewHolder(ItemGroupCardBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
