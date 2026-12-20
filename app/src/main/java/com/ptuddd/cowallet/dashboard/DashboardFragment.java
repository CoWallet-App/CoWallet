package com.ptuddd.cowallet.dashboard;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.ptuddd.cowallet.calendar.CalendarActivity;
import com.ptuddd.cowallet.category.CategoryActivity;
import com.ptuddd.cowallet.core.utils.NavConstants;
import com.ptuddd.cowallet.databinding.FragmentM2DashboardBinding;
import com.ptuddd.cowallet.transaction.data.M2DashboardSummary;
import com.ptuddd.cowallet.transaction.data.M2FormatUtils;
import com.ptuddd.cowallet.transaction.data.M2Transaction;
import com.ptuddd.cowallet.transaction.data.TransactionRepository;
import com.ptuddd.cowallet.transaction.form.TransactionFormActivity;
import com.ptuddd.cowallet.transaction.list.TransactionAdapter;
import com.ptuddd.cowallet.transaction.list.TransactionListActivity;

import java.util.Calendar;
import java.util.Date;
import java.util.List;

public class DashboardFragment extends Fragment {
    private FragmentM2DashboardBinding binding;
    private TransactionRepository repository;
    private TransactionAdapter recentAdapter;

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
        binding.fabAdd.setOnClickListener(v -> startActivity(new Intent(requireContext(), TransactionFormActivity.class)));
        binding.btnQuickAdd.setOnClickListener(v -> startActivity(new Intent(requireContext(), TransactionFormActivity.class)));
        binding.btnQuickList.setOnClickListener(v -> startActivity(new Intent(requireContext(), TransactionListActivity.class)));
        binding.btnQuickCategory.setOnClickListener(v -> startActivity(new Intent(requireContext(), CategoryActivity.class)));
        binding.btnQuickCalendar.setOnClickListener(v -> startActivity(new Intent(requireContext(), CalendarActivity.class)));
        binding.btnSeeAll.setOnClickListener(v -> startActivity(new Intent(requireContext(), TransactionListActivity.class)));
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
                        binding.tvTotalBalance.setText(M2FormatUtils.formatVnd(summary.totalBalance));
                        binding.tvMonthIncome.setText(M2FormatUtils.formatVnd(summary.monthIncome));
                        binding.tvMonthExpense.setText(M2FormatUtils.formatVnd(summary.monthExpense));
                        binding.tvGroupIOwe.setText(M2FormatUtils.formatVnd(summary.groupIOwe));
                        binding.tvGroupOwedToMe.setText(M2FormatUtils.formatVnd(summary.groupOwedToMe));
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
}
