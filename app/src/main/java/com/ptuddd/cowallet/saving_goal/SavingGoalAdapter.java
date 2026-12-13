package com.ptuddd.cowallet.saving_goal;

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
        holder.bind(goals.get(position));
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

        void bind(SavingGoal goal) {
            int percent = goal.getProgressPercent();
            boolean completed = percent >= 100;

            binding.tvGoalName.setText(goal.name);
            binding.progressGoal.setProgress(percent);
            binding.tvGoalAmounts.setText(
                    CurrencyUtils.formatVnd(goal.currentAmount)
                            + " / "
                            + CurrencyUtils.formatVnd(goal.targetAmount)
            );

            if (goal.deadline != null && !goal.deadline.trim().isEmpty()) {
                binding.tvGoalDeadline.setVisibility(View.VISIBLE);
                binding.tvGoalDeadline.setText("Hạn: " + formatIsoToDisplay(goal.deadline));
            } else {
                binding.tvGoalDeadline.setVisibility(View.GONE);
            }

            if (completed) {
                binding.tvGoalPercent.setText(R.string.m1_goal_completed);
                binding.tvGoalPercent.setBackgroundResource(R.drawable.bg_m1_badge_surface);
                int incomeColor = ContextCompat.getColor(binding.getRoot().getContext(), R.color.cw_income);
                binding.tvGoalPercent.setTextColor(incomeColor);
                binding.progressGoal.setIndicatorColor(incomeColor);
            } else {
                binding.tvGoalPercent.setText(percent + "%");
                binding.tvGoalPercent.setBackgroundResource(R.drawable.bg_m1_badge_gold);
                int badgeTextColor = ContextCompat.getColor(binding.getRoot().getContext(), R.color.cw_gold_badge_text);
                int goldColor = ContextCompat.getColor(binding.getRoot().getContext(), R.color.cw_gold);
                binding.tvGoalPercent.setTextColor(badgeTextColor);
                binding.progressGoal.setIndicatorColor(goldColor);
            }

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
