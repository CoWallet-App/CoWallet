package com.ptuddd.cowallet.saving_goal;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.ptuddd.cowallet.R;
import com.ptuddd.cowallet.auth.AuthValidator;
import com.ptuddd.cowallet.core.model.SavingGoal;
import com.ptuddd.cowallet.core.model.Wallet;
import com.ptuddd.cowallet.core.utils.CurrencyUtils;
import com.ptuddd.cowallet.databinding.DialogSavingGoalContributeBinding;
import com.ptuddd.cowallet.wallet.WalletUiHelper;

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

        BottomSheetDialog dialog = new BottomSheetDialog(context);
        DialogSavingGoalContributeBinding binding = DialogSavingGoalContributeBinding.inflate(
                LayoutInflater.from(context)
        );

        long remaining = Math.max(0L, goal.targetAmount - goal.currentAmount);
        binding.tvContributeGoalSummary.setText(
                "Mục tiêu: " + goal.name + " • Còn thiếu: " + CurrencyUtils.formatVnd(remaining)
        );

        final int[] selectedIndex = {0};
        Runnable bindChosenWallet = () -> {
            Wallet chosen = wallets.get(selectedIndex[0]);
            binding.tvContributeWalletName.setText(chosen.name);
            binding.tvContributeWalletBalance.setText("Số dư: " + CurrencyUtils.formatVnd(chosen.balance));
            WalletUiHelper.bindWalletIcon(
                    context,
                    binding.flContributeWalletIconBg,
                    binding.imgContributeWalletIcon,
                    chosen
            );
        };
        bindChosenWallet.run();

        binding.cardContributeWallet.setOnClickListener(v -> {
            String currentId = wallets.get(selectedIndex[0]).id;
            WalletUiHelper.showWalletPickerSheet(
                    context,
                    context.getString(R.string.m1_contribute_source_wallet),
                    wallets,
                    currentId,
                    (wallet, index) -> {
                        selectedIndex[0] = index;
                        bindChosenWallet.run();
                    }
            );
        });

        Runnable updatePreviewAndChips = () -> {
            String raw = binding.edtContributeAmount.getText() != null
                    ? binding.edtContributeAmount.getText().toString().trim() : "";
            long amount = Math.max(0L, AuthValidator.parseAmount(raw));

            long projectedTotal = goal.currentAmount + amount;
            int projectedPercent = goal.targetAmount > 0L
                    ? (int) Math.min(100L, (projectedTotal * 100L) / goal.targetAmount)
                    : 0;

            binding.tvContributeAfterPreview.setText(
                    "Sau khi nạp: Đã tích lũy "
                            + CurrencyUtils.formatVnd(projectedTotal)
                            + " (" + projectedPercent + "%)"
            );
            binding.progressContributeAfter.setProgress(projectedPercent);
            binding.progressContributeAfter.setIndicatorColor(ContextCompat.getColor(
                    context,
                    projectedPercent >= 100 ? R.color.cw_income : R.color.cw_gold
            ));

            applyChipState(context, binding.chipContribute500k, binding.tvContribute500k, binding.checkContribute500k, amount == 500_000L);
            applyChipState(context, binding.chipContribute1m, binding.tvContribute1m, binding.checkContribute1m, amount == 1_000_000L);
            applyChipState(context, binding.chipContribute2m, binding.tvContribute2m, binding.checkContribute2m, amount == 2_000_000L);
            boolean isRemaining = remaining > 0L
                    && amount == remaining
                    && amount != 500_000L
                    && amount != 1_000_000L
                    && amount != 2_000_000L;
            applyChipState(context, binding.chipFillRemaining, binding.tvFillRemaining, binding.checkFillRemaining, isRemaining);
        };

        WalletUiHelper.attachThousandFormatter(binding.edtContributeAmount, updatePreviewAndChips);

        binding.chipContribute500k.setOnClickListener(v -> setAmount(binding, 500_000L, updatePreviewAndChips));
        binding.chipContribute1m.setOnClickListener(v -> setAmount(binding, 1_000_000L, updatePreviewAndChips));
        binding.chipContribute2m.setOnClickListener(v -> setAmount(binding, 2_000_000L, updatePreviewAndChips));

        if (remaining > 0L) {
            binding.chipFillRemaining.setVisibility(View.VISIBLE);
            binding.chipFillRemaining.setOnClickListener(v -> setAmount(binding, remaining, updatePreviewAndChips));
        } else {
            binding.chipFillRemaining.setVisibility(View.GONE);
        }

        updatePreviewAndChips.run();

        binding.btnContributeCancel.setOnClickListener(v -> dialog.dismiss());
        binding.btnContributeConfirm.setOnClickListener(v -> {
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
        });

        dialog.setContentView(binding.getRoot());
        WalletUiHelper.makeBottomSheetTransparent(dialog);
        dialog.show();
    }

    private static void setAmount(
            DialogSavingGoalContributeBinding binding,
            long amount,
            Runnable refresh
    ) {
        binding.edtContributeAmount.setText(WalletUiHelper.formatGrouping(amount));
        if (binding.edtContributeAmount.getText() != null) {
            binding.edtContributeAmount.setSelection(binding.edtContributeAmount.getText().length());
        }
        refresh.run();
    }

    private static void applyChipState(
            Context context,
            LinearLayout chip,
            TextView label,
            ImageView check,
            boolean selected
    ) {
        chip.setSelected(selected);
        check.setVisibility(selected ? View.VISIBLE : View.GONE);
        label.setTextColor(ContextCompat.getColor(
                context,
                selected ? R.color.cw_primary : R.color.cw_text_primary
        ));
    }
}
