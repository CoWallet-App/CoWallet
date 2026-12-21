package com.ptuddd.cowallet.dashboard;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.ptuddd.cowallet.R;
import com.ptuddd.cowallet.analytics.personal_chart.AnalyticsBudgetHelper;
import com.ptuddd.cowallet.analytics.personal_chart.AnalyticsRepository;
import com.ptuddd.cowallet.calendar.CalendarActivity;
import com.ptuddd.cowallet.category.CategoryActivity;
import com.ptuddd.cowallet.core.model.Budget;
import com.ptuddd.cowallet.core.network.ResultCallback;
import com.ptuddd.cowallet.core.ui.MainActivity;
import com.ptuddd.cowallet.core.utils.NavConstants;
import com.ptuddd.cowallet.databinding.FragmentM2DashboardBinding;
import com.ptuddd.cowallet.transaction.data.M2DashboardSummary;
import com.ptuddd.cowallet.transaction.data.M2FormatUtils;
import com.ptuddd.cowallet.transaction.data.M2Transaction;
import com.ptuddd.cowallet.transaction.data.TransactionRepository;
import com.ptuddd.cowallet.transaction.form.TransactionFormActivity;
import com.ptuddd.cowallet.transaction.list.TransactionAdapter;
import com.ptuddd.cowallet.transaction.list.TransactionListActivity;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DashboardFragment extends Fragment {
    private FragmentM2DashboardBinding binding;
    private TransactionRepository repository;
    private AnalyticsRepository analyticsRepository;
    private TransactionAdapter recentAdapter;

    private double currentMonthExpense = 0;
    private long currentTotalBudgetLimit = 0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentM2DashboardBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repository = new TransactionRepository(requireContext());
        analyticsRepository = new AnalyticsRepository(requireContext());

        Calendar now = Calendar.getInstance();
        binding.tvMonthLabel.setText("Tháng " + (now.get(Calendar.MONTH) + 1) + "/" + now.get(Calendar.YEAR));

        recentAdapter = new TransactionAdapter(tx -> {
            Intent intent = new Intent(requireContext(), TransactionFormActivity.class);
            intent.putExtra(NavConstants.EXTRA_TRANSACTION_ID, tx.id);
            startActivity(intent);
        });
        binding.rvRecentTransactions.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvRecentTransactions.setAdapter(recentAdapter);

        binding.btnRefresh.setOnClickListener(v -> loadDashboard());
        binding.btnSearchQuick.setOnClickListener(v -> startActivity(new Intent(requireContext(), TransactionListActivity.class)));
        binding.fabAdd.setOnClickListener(v -> startActivity(new Intent(requireContext(), TransactionFormActivity.class)));
        binding.btnQuickList.setOnClickListener(v -> startActivity(new Intent(requireContext(), TransactionListActivity.class)));
        binding.btnQuickCategory.setOnClickListener(v -> startActivity(new Intent(requireContext(), CategoryActivity.class)));
        binding.btnQuickCalendar.setOnClickListener(v -> startActivity(new Intent(requireContext(), CalendarActivity.class)));
        binding.btnSeeAll.setOnClickListener(v -> startActivity(new Intent(requireContext(), TransactionListActivity.class)));

        View.OnClickListener openAnalytics = v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).navigateToTab(R.id.nav_analytics);
            }
        };
        binding.btnQuickBudget.setOnClickListener(openAnalytics);
        binding.cardBudgetSummary.setOnClickListener(openAnalytics);

        binding.cardGroupSummary.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).navigateToTab(R.id.nav_groups);
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        loadDashboard();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private void loadDashboard() {
        if (binding == null) {
            return;
        }
        binding.progressBar.setVisibility(View.VISIBLE);
        Calendar now = Calendar.getInstance();
        Date[] monthRange = M2FormatUtils.getMonthRange(now.get(Calendar.YEAR), now.get(Calendar.MONTH));

        repository.getDashboardSummary(monthRange[0], monthRange[1],
                new TransactionRepository.DataCallback<M2DashboardSummary>() {
                    @Override
                    public void onSuccess(M2DashboardSummary summary) {
                        if (binding == null || !isAdded()) {
                            return;
                        }
                        binding.progressBar.setVisibility(View.GONE);
                        currentMonthExpense = summary.monthExpense;

                        binding.tvTotalBalance.setText(M2FormatUtils.formatVnd(summary.totalBalance));
                        binding.tvMonthIncome.setText("Thu: +" + M2FormatUtils.formatVnd(summary.monthIncome));
                        binding.tvMonthExpense.setText("Chi: -" + M2FormatUtils.formatVnd(summary.monthExpense));

                        double netGroup = summary.groupOwedToMe - summary.groupIOwe;
                        String prefix = netGroup >= 0 ? "+" : "-";
                        binding.tvGroupNet.setText(prefix + M2FormatUtils.formatVnd(Math.abs(netGroup)));
                        binding.tvGroupNet.setTextColor(ContextCompat.getColor(
                                requireContext(),
                                netGroup >= 0 ? R.color.cw_income : R.color.cw_expense
                        ));
                        binding.tvGroupBreakdown.setText("Nhận: " + M2FormatUtils.formatCompactVnd(summary.groupOwedToMe)
                                + " • Nợ: " + M2FormatUtils.formatCompactVnd(summary.groupIOwe));

                        renderBudgetCard();
                    }

                    @Override
                    public void onError(String message) {
                        if (binding == null || !isAdded()) {
                            return;
                        }
                        binding.progressBar.setVisibility(View.GONE);
                        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                    }
                });

        String monthKey = new SimpleDateFormat("yyyy-MM", Locale.US).format(now.getTime());
        analyticsRepository.getBudgets(monthKey, new ResultCallback<List<Budget>>() {
            @Override
            public void onSuccess(List<Budget> data) {
                if (binding == null || !isAdded()) {
                    return;
                }
                long sum = 0;
                if (data != null) {
                    for (Budget b : data) {
                        if (b != null && b.limitAmount > 0) {
                            sum += b.limitAmount;
                        }
                    }
                }
                currentTotalBudgetLimit = sum;
                renderBudgetCard();
            }

            @Override
            public void onError(String error) {
            }
        });

        repository.getTransactions(null, null, null, null, null, null, 5,
                new TransactionRepository.DataCallback<List<M2Transaction>>() {
                    @Override
                    public void onSuccess(List<M2Transaction> data) {
                        if (binding == null || !isAdded()) {
                            return;
                        }
                        recentAdapter.submitList(data);
                        binding.tvEmptyRecent.setVisibility(data.isEmpty() ? View.VISIBLE : View.GONE);
                    }

                    @Override
                    public void onError(String message) {
                    }
                });
    }

    private void renderBudgetCard() {
        if (binding == null || !isAdded()) {
            return;
        }
        if (currentTotalBudgetLimit <= 0) {
            binding.tvBudgetPercent.setText("--");
            binding.tvBudgetSummaryText.setText("Chưa đặt hạn mức");
            AnalyticsBudgetHelper.renderProgressTrack(
                    requireContext(),
                    binding.budgetProgressTrack,
                    0f,
                    ContextCompat.getColor(requireContext(), R.color.cw_primary)
            );
            return;
        }

        float pct = (float) ((currentMonthExpense * 100.0) / currentTotalBudgetLimit);
        int fillColor = ContextCompat.getColor(
                requireContext(),
                pct >= 100f ? R.color.cw_expense : (pct >= 80f ? R.color.cw_gold : R.color.cw_primary)
        );
        binding.tvBudgetPercent.setText(String.format(Locale.getDefault(), "%.0f%%", pct));
        binding.tvBudgetPercent.setTextColor(fillColor);
        binding.tvBudgetSummaryText.setText(
                M2FormatUtils.formatCompactVnd(currentMonthExpense)
                        + " / " + M2FormatUtils.formatCompactVnd(currentTotalBudgetLimit)
        );
        AnalyticsBudgetHelper.renderProgressTrack(requireContext(), binding.budgetProgressTrack, pct, fillColor);
    }
}
