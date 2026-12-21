package com.ptuddd.cowallet.group.debt;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.ptuddd.cowallet.core.model.UserProfile;
import com.ptuddd.cowallet.core.session.SessionManager;
import com.ptuddd.cowallet.databinding.ItemGroupDebtBinding;
import com.ptuddd.cowallet.group.list.GroupRepository;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class DebtSuggestionAdapter extends RecyclerView.Adapter<DebtSuggestionAdapter.ViewHolder> {

    public interface OnSettleClickListener {
        void onSettleClick(DebtSimplifier.TransferSuggestion suggestion);
    }

    private final List<DebtSimplifier.TransferSuggestion> items = new ArrayList<>();
    private final Map<String, UserProfile> profiles = new HashMap<>();
    private final OnSettleClickListener listener;
    private final NumberFormat vndFormat = NumberFormat.getInstance(new Locale("vi", "VN"));

    public DebtSuggestionAdapter(OnSettleClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<DebtSimplifier.TransferSuggestion> list, Map<String, UserProfile> profileMap) {
        items.clear();
        if (list != null) items.addAll(list);
        profiles.clear();
        if (profileMap != null) profiles.putAll(profileMap);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemGroupDebtBinding binding = ItemGroupDebtBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        DebtSimplifier.TransferSuggestion item = items.get(position);
        String fromName = GroupRepository.displayName(profiles, item.fromUserId);
        String toName = GroupRepository.displayName(profiles, item.toUserId);

        holder.binding.tvDebtFlow.setText(fromName + " → " + toName);
        holder.binding.tvDebtAmount.setText(vndFormat.format(item.amount) + " đ");

        UserProfile receiver = profiles.get(item.toUserId);
        String bankText = "Chưa cập nhật STK";
        String copyValue = "";
        if (receiver != null && receiver.bankAccountNo != null && !receiver.bankAccountNo.trim().isEmpty()) {
            String bank = receiver.bankName != null ? receiver.bankName + " • " : "";
            bankText = bank + receiver.bankAccountNo;
            copyValue = receiver.bankAccountNo;
        }
        holder.binding.tvReceiverBank.setText(bankText);

        String finalCopy = copyValue;
        holder.binding.btnCopyBank.setOnClickListener(v -> {
            if (finalCopy.isEmpty()) {
                Toast.makeText(v.getContext(), "Người nhận chưa cập nhật STK", Toast.LENGTH_SHORT).show();
                return;
            }
            ClipboardManager cm = (ClipboardManager) v.getContext().getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("Bank Account", finalCopy));
            Toast.makeText(v.getContext(), "Đã sao chép STK: " + finalCopy, Toast.LENGTH_SHORT).show();
        });

        String myUserId = SessionManager.getInstance(holder.itemView.getContext()).getUserId();
        boolean isReceiver = item.toUserId != null && item.toUserId.equals(myUserId);
        holder.binding.btnSettleNow.setEnabled(isReceiver);
        holder.binding.btnSettleNow.setText(isReceiver ? "GẠCH NỢ (SETTLE UP)" : "Chờ người nhận xác nhận");
        holder.binding.btnSettleNow.setOnClickListener(v -> {
            if (isReceiver && listener != null) listener.onSettleClick(item);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemGroupDebtBinding binding;

        ViewHolder(ItemGroupDebtBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
