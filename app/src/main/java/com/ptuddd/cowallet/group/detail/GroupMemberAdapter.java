package com.ptuddd.cowallet.group.detail;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.ptuddd.cowallet.core.model.GroupMember;
import com.ptuddd.cowallet.core.model.UserProfile;
import com.ptuddd.cowallet.databinding.ItemGroupMemberBinding;
import com.ptuddd.cowallet.group.list.GroupRepository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GroupMemberAdapter extends RecyclerView.Adapter<GroupMemberAdapter.ViewHolder> {

    private final List<GroupMember> items = new ArrayList<>();
    private final Map<String, UserProfile> profiles = new HashMap<>();

    public void submitList(List<GroupMember> list, Map<String, UserProfile> profileMap) {
        items.clear();
        if (list != null) items.addAll(list);
        profiles.clear();
        if (profileMap != null) profiles.putAll(profileMap);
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
        holder.binding.tvMemberName.setText(GroupRepository.displayName(profiles, m.userId));
        holder.binding.tvMemberRole.setText(m.role != null ? m.role : "MEMBER");

        UserProfile p = profiles.get(m.userId);
        if (p != null && p.bankAccountNo != null && !p.bankAccountNo.trim().isEmpty()) {
            String bank = p.bankName != null ? p.bankName + " • " : "";
            holder.binding.tvMemberBank.setText(bank + p.bankAccountNo);
        } else {
            holder.binding.tvMemberBank.setText("Chưa cập nhật STK");
        }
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
