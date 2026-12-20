package com.ptuddd.cowallet.group.debt;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.ptuddd.cowallet.databinding.ItemGroupDebtBinding;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class DebtSuggestionAdapter extends RecyclerView.Adapter<DebtSuggestionAdapter.ViewHolder> {

    public interface OnSettleClickListener {
        void onSettleClick(DebtSimplifier.TransferSuggestion suggestion);
    }

    private final List<DebtSimplifier.TransferSuggestion> items = new ArrayList<>();
    private final OnSettleClickListener listener;
    private final NumberFormat vndFormat = NumberFormat.getInstance(new Locale("vi", "VN"));

    public DebtSuggestionAdapter(OnSettleClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<DebtSimplifier.TransferSuggestion> list) {
        items.clear();
        if (list != null) items.addAll(list);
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
        String fromShort = item.fromUserId.length() > 6 ? item.fromUserId.substring(0, 6) : item.fromUserId;
        String toShort = item.toUserId.length() > 6 ? item.toUserId.substring(0, 6) : item.toUserId;

        holder.binding.tvDebtFlow.setText(fromShort + " → " + toShort);
        holder.binding.tvDebtAmount.setText(vndFormat.format(item.amount) + " đ");
        holder.binding.tvReceiverBank.setText("STK người nhận: xem hồ sơ " + toShort);

        holder.binding.btnCopyBank.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) v.getContext().getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("Receiver ID", item.toUserId));
            Toast.makeText(v.getContext(), "Đã sao chép thông tin người nhận", Toast.LENGTH_SHORT).show();
        });

        holder.binding.btnSettleNow.setOnClickListener(v -> {
            if (listener != null) listener.onSettleClick(item);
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
