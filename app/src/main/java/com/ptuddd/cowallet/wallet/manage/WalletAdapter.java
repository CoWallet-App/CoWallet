package com.ptuddd.cowallet.wallet.manage;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.ptuddd.cowallet.R;
import com.ptuddd.cowallet.core.model.Wallet;
import com.ptuddd.cowallet.core.utils.CurrencyUtils;
import com.ptuddd.cowallet.databinding.ItemWalletBinding;

import java.util.ArrayList;
import java.util.List;

public class WalletAdapter extends RecyclerView.Adapter<WalletAdapter.WalletViewHolder> {

    public interface OnWalletClickListener {
        void onWalletClick(Wallet wallet);
    }

    private final List<Wallet> wallets = new ArrayList<>();
    private final OnWalletClickListener listener;

    public WalletAdapter(OnWalletClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<Wallet> items) {
        wallets.clear();
        if (items != null) {
            wallets.addAll(items);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public WalletViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemWalletBinding binding = ItemWalletBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new WalletViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull WalletViewHolder holder, int position) {
        holder.bind(wallets.get(position));
    }

    @Override
    public int getItemCount() {
        return wallets.size();
    }

    class WalletViewHolder extends RecyclerView.ViewHolder {

        private final ItemWalletBinding binding;

        WalletViewHolder(ItemWalletBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Wallet wallet) {
            binding.tvWalletName.setText(wallet.name);
            binding.tvWalletType.setText(WalletRepository.getTypeDisplayName(wallet.type));
            binding.tvWalletBalance.setText(CurrencyUtils.formatVnd(wallet.balance));

            int iconRes = resolveWalletIcon(wallet.type);
            binding.imgWalletIcon.setImageResource(iconRes);

            int accentColor = resolveColor(wallet.colorHex);
            binding.flWalletIconBg.setBackgroundTintList(ColorStateList.valueOf(adjustAlpha(accentColor, 0.16f)));
            binding.imgWalletIcon.setImageTintList(ColorStateList.valueOf(accentColor));

            binding.getRoot().setOnClickListener(v -> {
                if (listener != null) {
                    listener.onWalletClick(wallet);
                }
            });
        }

        private int resolveWalletIcon(String type) {
            if (WalletRepository.TYPE_BANK.equals(type)) {
                return R.drawable.ic_wallet_bank;
            }
            if (WalletRepository.TYPE_EWALLET.equals(type)) {
                return R.drawable.ic_wallet_ewallet;
            }
            return R.drawable.ic_wallet_cash;
        }

        private int resolveColor(String colorHex) {
            if (colorHex != null && !colorHex.trim().isEmpty()) {
                try {
                    return Color.parseColor(colorHex.trim());
                } catch (IllegalArgumentException ignored) {
                }
            }
            return ContextCompat.getColor(binding.getRoot().getContext(), R.color.cw_primary);
        }

        private int adjustAlpha(int color, float factor) {
            int alpha = Math.round(255 * factor);
            return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
        }
    }
}
