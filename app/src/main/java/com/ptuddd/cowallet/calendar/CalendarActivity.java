package com.ptuddd.cowallet.calendar;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.ptuddd.cowallet.core.utils.NavConstants;
import com.ptuddd.cowallet.databinding.ActivityCalendarCashflowBinding;
import com.ptuddd.cowallet.transaction.data.M2FormatUtils;
import com.ptuddd.cowallet.transaction.data.M2Transaction;
import com.ptuddd.cowallet.transaction.data.TransactionRepository;
import com.ptuddd.cowallet.transaction.form.TransactionFormActivity;
import com.ptuddd.cowallet.transaction.list.TransactionAdapter;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CalendarActivity extends AppCompatActivity {
    private ActivityCalendarCashflowBinding binding;
    private TransactionRepository repository;
    private CalendarDayAdapter dayAdapter;
    private TransactionAdapter transactionAdapter;

    private final Calendar displayedMonth = Calendar.getInstance();
    private Date selectedDate = new Date();
    private String selectedDateKey;
    private final List<M2Transaction> monthTransactions = new ArrayList<>();
    private final List<CalendarDayCell> currentCells = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCalendarCashflowBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = new TransactionRepository(this);
        selectedDateKey = M2FormatUtils.toDateKey(selectedDate);
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        dayAdapter = new CalendarDayAdapter(cell -> {
            selectedDate = cell.date;
            selectedDateKey = cell.dateKey;
            dayAdapter.submitData(currentCells, selectedDateKey);
            renderSelectedDayTransactions();
        });
        binding.rvCalendarGrid.setLayoutManager(new GridLayoutManager(this, 7));
        binding.rvCalendarGrid.setAdapter(dayAdapter);

        transactionAdapter = new TransactionAdapter(tx -> {
            Intent intent = new Intent(this, TransactionFormActivity.class);
            intent.putExtra(NavConstants.EXTRA_TRANSACTION_ID, tx.id);
            startActivity(intent);
        });
        binding.rvDayTransactions.setLayoutManager(new LinearLayoutManager(this));
        binding.rvDayTransactions.setAdapter(transactionAdapter);

        binding.btnPrevMonth.setOnClickListener(v -> {
            displayedMonth.add(Calendar.MONTH, -1);
            selectFirstDayOfDisplayedMonth();
            loadMonthData();
        });
        binding.btnNextMonth.setOnClickListener(v -> {
            displayedMonth.add(Calendar.MONTH, 1);
            selectFirstDayOfDisplayedMonth();
            loadMonthData();
        });
        binding.fabAdd.setOnClickListener(v -> {
            Intent intent = new Intent(this, TransactionFormActivity.class);
            intent.putExtra(NavConstants.EXTRA_SELECTED_DATE, M2FormatUtils.toIsoUtc(selectedDate));
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadMonthData();
    }

    private void selectFirstDayOfDisplayedMonth() {
        Calendar now = Calendar.getInstance();
        if (displayedMonth.get(Calendar.YEAR) == now.get(Calendar.YEAR)
                && displayedMonth.get(Calendar.MONTH) == now.get(Calendar.MONTH)) {
            selectedDate = now.getTime();
        } else {
            Calendar first = (Calendar) displayedMonth.clone();
            first.set(Calendar.DAY_OF_MONTH, 1);
            selectedDate = first.getTime();
        }
        selectedDateKey = M2FormatUtils.toDateKey(selectedDate);
    }

    private void loadMonthData() {
        int year = displayedMonth.get(Calendar.YEAR);
        int month = displayedMonth.get(Calendar.MONTH);
        binding.tvMonthTitle.setText("Tháng " + (month + 1) + "/" + year);
        binding.progressBar.setVisibility(View.VISIBLE);

        Date[] range = M2FormatUtils.getMonthRange(year, month);
        repository.getTransactions(range[0], range[1], null, null, null, null, null,
                new TransactionRepository.DataCallback<List<M2Transaction>>() {
                    @Override
                    public void onSuccess(List<M2Transaction> data) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        binding.progressBar.setVisibility(View.GONE);
                        monthTransactions.clear();
                        monthTransactions.addAll(data);
                        buildMonthGrid(year, month);
                        renderSelectedDayTransactions();
                    }

                    @Override
                    public void onError(String message) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        binding.progressBar.setVisibility(View.GONE);
                        Toast.makeText(CalendarActivity.this, message, Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void buildMonthGrid(int year, int month) {
        Map<String, double[]> dailyTotals = new HashMap<>();
        double monthIncome = 0;
        double monthExpense = 0;

        for (M2Transaction tx : monthTransactions) {
            String key = M2FormatUtils.toDateKey(M2FormatUtils.parseIso(tx.transactionDate));
            double[] totals = dailyTotals.computeIfAbsent(key, k -> new double[]{0, 0});
            if ("INCOME".equals(tx.type)) {
                totals[0] += tx.amount;
                monthIncome += tx.amount;
            } else {
                totals[1] += tx.amount;
                monthExpense += tx.amount;
            }
        }

        binding.tvMonthIncome.setText("+" + M2FormatUtils.formatVnd(monthIncome));
        binding.tvMonthExpense.setText("-" + M2FormatUtils.formatVnd(monthExpense));
        double net = monthIncome - monthExpense;
        binding.tvMonthNet.setText((net >= 0 ? "+" : "-") + M2FormatUtils.formatVnd(Math.abs(net)));

        currentCells.clear();
        Calendar cal = Calendar.getInstance();
        cal.clear();
        cal.set(year, month, 1);
        int offset = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7;
        for (int i = 0; i < offset; i++) {
            currentCells.add(new CalendarDayCell(0, "", null));
        }

        int maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH);
        for (int d = 1; d <= maxDay; d++) {
            cal.set(year, month, d, 12, 0, 0);
            Date date = cal.getTime();
            String key = M2FormatUtils.toDateKey(date);
            CalendarDayCell cell = new CalendarDayCell(d, key, date);
            double[] totals = dailyTotals.get(key);
            if (totals != null) {
                cell.income = totals[0];
                cell.expense = totals[1];
            }
            currentCells.add(cell);
        }
        dayAdapter.submitData(currentCells, selectedDateKey);
    }

    private void renderSelectedDayTransactions() {
        List<M2Transaction> dayItems = new ArrayList<>();
        double income = 0;
        double expense = 0;
        for (M2Transaction tx : monthTransactions) {
            String key = M2FormatUtils.toDateKey(M2FormatUtils.parseIso(tx.transactionDate));
            if (key.equals(selectedDateKey)) {
                dayItems.add(tx);
                if ("INCOME".equals(tx.type)) {
                    income += tx.amount;
                } else {
                    expense += tx.amount;
                }
            }
        }
        binding.tvSelectedDateTitle.setText("Ngày " + M2FormatUtils.formatDisplayDate(selectedDate));
        binding.tvSelectedDaySummary.setText("+" + M2FormatUtils.formatCompactVnd(income)
                + " / -" + M2FormatUtils.formatCompactVnd(expense));
        transactionAdapter.submitList(dayItems);
        binding.tvDayEmpty.setVisibility(dayItems.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
