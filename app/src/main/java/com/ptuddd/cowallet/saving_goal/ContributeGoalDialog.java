package com.ptuddd.cowallet.saving_goal;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.ptuddd.cowallet.R;
import com.ptuddd.cowallet.auth.AuthValidator;
import com.ptuddd.cowallet.core.model.SavingGoal;
import com.ptuddd.cowallet.core.model.Wallet;
import com.ptuddd.cowallet.core.utils.CurrencyUtils;
import com.ptuddd.cowallet.databinding.DialogSavingGoalContributeBinding;

import java.util.ArrayList;
import java.util.List;

public final class ContributeGoalDialog {

    public interface OnContributeConfirmedListener {
        void onConfirm(SavingGoal goal, Wallet sourceWallet, long amount);
    }

    private ContributeGoalDialog() {
    }

    public static void show(
            Context context,
            SavingGoal goal,
            List<Wallet> wallets,
            OnContributeConfirmedListener listener
    ) {
        if (wallets == null || wallets.isEmpty()) {
            Toast.makeText(context, R.string.m1_contribute_no_wallet, Toast.LENGTH_SHORT).show();
            return;
        }

        DialogSavingGoalContributeBinding binding = DialogSavingGoalContributeBinding.inflate(
                LayoutInflater.from(context)
        );

        long remaining = Math.max(0L, goal.targetAmount - goal.currentAmount);
        binding.tvContributeGoalSummary.setText(
                goal.name + " • Còn thiếu: " + CurrencyUtils.formatVnd(remaining)
        );

        List<String> walletLabels = new ArrayList<>();
        for (Wallet wallet : wallets) {
            walletLabels.add(wallet.name + " (" + CurrencyUtils.formatVnd(wallet.balance) + ")");
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                context,
                android.R.layout.simple_list_item_1,
                walletLabels
        );
        binding.actvContributeWallet.setAdapter(adapter);

        final int[] selectedIndex = {0};
        binding.actvContributeWallet.setText(walletLabels.get(0), false);
        binding.actvContributeWallet.setOnItemClickListener(
                (parent, view, position, id) -> selectedIndex[0] = position
        );

        if (remaining > 0L) {
            binding.chipFillRemaining.setVisibility(View.VISIBLE);
            binding.chipFillRemaining.setOnClickListener(v ->
                    binding.edtContributeAmount.setText(String.valueOf(remaining))
            );
        } else {
            binding.chipFillRemaining.setVisibility(View.GONE);
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.m1_contribute_title)
                .setView(binding.getRoot())
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.m1_btn_contribute, null)
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            binding.tilContributeAmount.setError(null);
            Wallet chosen = wallets.get(selectedIndex[0]);
            String raw = binding.edtContributeAmount.getText() != null
                    ? binding.edtContributeAmount.getText().toString().trim() : "";
            long amount = AuthValidator.parseAmount(raw);

            if (amount <= 0L) {
                binding.tilContributeAmount.setError("Số tiền nạp phải lớn hơn 0");
                return;
            }
            if (amount > chosen.balance) {
                binding.tilContributeAmount.setError("Số dư ví nguồn không đủ");
                return;
            }

            dialog.dismiss();
            if (listener != null) {
                listener.onConfirm(goal, chosen, amount);
            }
        }));

        dialog.show();
    }
}
