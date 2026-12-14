package com.ptuddd.cowallet.saving_goal;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.ptuddd.cowallet.R;
import com.ptuddd.cowallet.core.model.SavingGoal;
import com.ptuddd.cowallet.core.utils.CurrencyUtils;
import com.ptuddd.cowallet.databinding.ItemSavingGoalBinding;
import com.ptuddd.cowallet.wallet.WalletUiHelper;

import java.util.ArrayList;
import java.util.List;

public class SavingGoalAdapter extends RecyclerView.Adapter<SavingGoalAdapter.GoalViewHolder> {

    public interface OnSavingGoalActionListener {
        void onGoalClick(SavingGoal goal);

        void onContributeClick(SavingGoal goal);
    }

    private final List<SavingGoal> goals = new ArrayList<>();
    private final OnSavingGoalActionListener listener;

    public SavingGoalAdapter(OnSavingGoalActionListener listener) {
        this.listener = listener;
    }

    public void submitList(List<SavingGoal> items) {
        goals.clear();
        if (items != null) {
            goals.addAll(items);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public GoalViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemSavingGoalBinding binding = ItemSavingGoalBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new GoalViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull GoalViewHolder holder, int position) {
        holder.bind(goals.get(position), position == goals.size() - 1);
    }

    @Override
    public int getItemCount() {
        return goals.size();
    }

    class GoalViewHolder extends RecyclerView.ViewHolder {

        private final ItemSavingGoalBinding binding;

        GoalViewHolder(ItemSavingGoalBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(SavingGoal goal, boolean isLast) {
            Context context = binding.getRoot().getContext();
            int percent = goal.getProgressPercent();
            boolean completed = percent >= 100;

            String iconKey = SavingGoalIconStore.getIconKey(context, goal.id, goal.name);
            int iconRes = SavingGoalIconStore.resolveDrawable(iconKey);
            int iconTint = SavingGoalIconStore.resolveTintColor(context, iconKey);
            binding.imgGoalIcon.setImageResource(iconRes);
            binding.imgGoalIcon.setImageTintList(ColorStateList.valueOf(iconTint));
            binding.flGoalIconBg.setBackgroundTintList(
                    ColorStateList.valueOf(WalletUiHelper.adjustAlpha(iconTint, 0.14f))
            );

            binding.tvGoalName.setText(goal.name);
            if (goal.deadline != null && !goal.deadline.trim().isEmpty()) {
                binding.tvGoalDeadline.setVisibility(View.VISIBLE);
                binding.tvGoalDeadline.setText("• Hạn: " + formatIsoToDisplay(goal.deadline));
            } else {
                binding.tvGoalDeadline.setVisibility(View.GONE);
            }

            binding.tvGoalAmounts.setText(
                    "Đã tích lũy: "
                            + CurrencyUtils.formatVnd(goal.currentAmount)
                            + " / "
                            + CurrencyUtils.formatVnd(goal.targetAmount)
                            + " (" + percent + "%)"
            );
            binding.progressGoal.setProgress(percent);

            if (completed) {
                int incomeColor = ContextCompat.getColor(context, R.color.cw_income);
                binding.progressGoal.setIndicatorColor(incomeColor);
                binding.btnGoalContribute.setText(R.string.m1_goal_completed);
                binding.btnGoalContribute.setTextColor(incomeColor);
            } else {
                int goldColor = ContextCompat.getColor(context, R.color.cw_gold);
                int goldText = ContextCompat.getColor(context, R.color.cw_gold_badge_text);
                binding.progressGoal.setIndicatorColor(goldColor);
                binding.btnGoalContribute.setText(R.string.m1_btn_contribute);
                binding.btnGoalContribute.setTextColor(goldText);
            }

            binding.dividerGoalItem.setVisibility(isLast ? View.GONE : View.VISIBLE);

            binding.getRoot().setOnClickListener(v -> {
                if (listener != null) {
                    listener.onGoalClick(goal);
                }
            });

            binding.btnGoalContribute.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onContributeClick(goal);
                }
            });
        }

        private String formatIsoToDisplay(String isoDate) {
            String clean = isoDate.length() >= 10 ? isoDate.substring(0, 10) : isoDate;
            String[] parts = clean.split("-");
            if (parts.length == 3) {
                return parts[2] + "/" + parts[1] + "/" + parts[0];
            }
            return isoDate;
        }
    }
}
