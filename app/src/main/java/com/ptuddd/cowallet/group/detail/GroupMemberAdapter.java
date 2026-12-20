package com.ptuddd.cowallet.group.detail;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.ptuddd.cowallet.core.model.GroupMember;
import com.ptuddd.cowallet.databinding.ItemGroupMemberBinding;

import java.util.ArrayList;
import java.util.List;

public class GroupMemberAdapter extends RecyclerView.Adapter<GroupMemberAdapter.ViewHolder> {

    private final List<GroupMember> items = new ArrayList<>();

    public void submitList(List<GroupMember> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemGroupMemberBinding binding = ItemGroupMemberBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        GroupMember m = items.get(position);
        String shortId = m.userId != null && m.userId.length() > 8 ? m.userId.substring(0, 8) : m.userId;
        holder.binding.tvMemberName.setText("Thành viên " + shortId);
        holder.binding.tvMemberRole.setText(m.role != null ? m.role : "member");
        holder.binding.tvMemberBank.setText("Đã tham gia nhóm");
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemGroupMemberBinding binding;

        ViewHolder(ItemGroupMemberBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
