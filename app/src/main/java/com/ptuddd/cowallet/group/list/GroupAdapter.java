package com.ptuddd.cowallet.group.list;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.ptuddd.cowallet.core.model.Group;
import com.ptuddd.cowallet.databinding.ItemGroupCardBinding;

import java.util.ArrayList;
import java.util.List;

public class GroupAdapter extends RecyclerView.Adapter<GroupAdapter.ViewHolder> {

    public interface OnGroupClickListener {
        void onGroupClick(Group group);
    }

    private final List<Group> items = new ArrayList<>();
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
        holder.binding.tvGroupMeta.setText("Mã mời: " + (g.inviteCode != null ? g.inviteCode : "------"));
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
