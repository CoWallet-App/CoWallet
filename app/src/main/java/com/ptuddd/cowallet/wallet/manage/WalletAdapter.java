package com.ptuddd.cowallet.wallet.manage;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.ptuddd.cowallet.core.model.Wallet;
import com.ptuddd.cowallet.core.utils.CurrencyUtils;
import com.ptuddd.cowallet.databinding.ItemWalletBinding;
import com.ptuddd.cowallet.wallet.WalletUiHelper;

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
        holder.bind(wallets.get(position), position == wallets.size() - 1);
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

        void bind(Wallet wallet, boolean isLast) {
            Context context = binding.getRoot().getContext();
            binding.tvWalletName.setText(wallet.name);
            binding.tvWalletType.setText(WalletRepository.getTypeDisplayName(wallet.type));
            binding.tvWalletBalance.setText(CurrencyUtils.formatVnd(wallet.balance));
            WalletUiHelper.bindWalletIcon(context, binding.flWalletIconBg, binding.imgWalletIcon, wallet);
            binding.dividerWalletItem.setVisibility(isLast ? View.GONE : View.VISIBLE);

            binding.getRoot().setOnClickListener(v -> {
                if (listener != null) {
                    listener.onWalletClick(wallet);
                }
            });
        }
    }
}
