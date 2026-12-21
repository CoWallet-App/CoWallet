package com.ptuddd.cowallet.group.expense;

import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.ptuddd.cowallet.core.model.GroupMember;
import com.ptuddd.cowallet.core.model.UserProfile;
import com.ptuddd.cowallet.databinding.ItemGroupSplitMemberBinding;
import com.ptuddd.cowallet.group.list.GroupRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class SplitMemberAdapter extends RecyclerView.Adapter<SplitMemberAdapter.ViewHolder> {

    public static class MemberSplitItem {
        public final String userId;
        public final String displayName;
        public boolean selected = true;
        public double inputValue = 0;

        public MemberSplitItem(String userId, String displayName) {
            this.userId = userId;
            this.displayName = displayName;
        }
    }

    private final List<MemberSplitItem> items = new ArrayList<>();
    private String splitMode = "EQUAL";

    public void setMembers(List<GroupMember> members, Map<String, UserProfile> profiles) {
        items.clear();
        if (members != null) {
            for (GroupMember m : members) {
                items.add(new MemberSplitItem(m.userId, GroupRepository.displayName(profiles, m.userId)));
            }
        }
        notifyDataSetChanged();
    }

    public void setSplitMode(String mode) {
        if (!mode.equals(this.splitMode)) {
            for (MemberSplitItem item : items) {
                item.inputValue = 0;
            }
        }
        this.splitMode = mode;
        notifyDataSetChanged();
    }

    public List<MemberSplitItem> getItems() {
        return items;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemGroupSplitMemberBinding binding = ItemGroupSplitMemberBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        MemberSplitItem item = items.get(position);
        holder.binding.cbMemberSelected.setOnCheckedChangeListener(null);
        holder.binding.cbMemberSelected.setText(item.displayName);
        holder.binding.cbMemberSelected.setChecked(item.selected);
        holder.binding.cbMemberSelected.setOnCheckedChangeListener((b, isChecked) -> item.selected = isChecked);

        if ("EQUAL".equals(splitMode)) {
            holder.binding.etMemberShare.setVisibility(View.GONE);
        } else {
            holder.binding.etMemberShare.setVisibility(View.VISIBLE);
            boolean isPercent = "PERCENT".equals(splitMode);
            holder.binding.etMemberShare.setHint(isPercent ? "%" : "VNĐ");
            holder.binding.etMemberShare.setInputType(isPercent
                    ? (InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL)
                    : InputType.TYPE_CLASS_NUMBER);

            if (holder.watcher != null) {
                holder.binding.etMemberShare.removeTextChangedListener(holder.watcher);
            }
            String formatted = item.inputValue > 0
                    ? (isPercent ? String.valueOf(item.inputValue) : String.valueOf(Math.round(item.inputValue)))
                    : "";
            holder.binding.etMemberShare.setText(formatted);
            holder.watcher = new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
                @Override
                public void afterTextChanged(Editable s) {
                    try {
                        item.inputValue = s.length() > 0 ? Double.parseDouble(s.toString().trim()) : 0;
                    } catch (NumberFormatException e) {
                        item.inputValue = 0;
                    }
                }
            };
            holder.binding.etMemberShare.addTextChangedListener(holder.watcher);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemGroupSplitMemberBinding binding;
        TextWatcher watcher;

        ViewHolder(ItemGroupSplitMemberBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
