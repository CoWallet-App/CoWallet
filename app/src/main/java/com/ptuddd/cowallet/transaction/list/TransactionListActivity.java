package com.ptuddd.cowallet.transaction.list;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.ptuddd.cowallet.R;
import com.ptuddd.cowallet.core.utils.NavConstants;
import com.ptuddd.cowallet.databinding.ActivityTransactionListBinding;
import com.ptuddd.cowallet.transaction.data.M2Category;
import com.ptuddd.cowallet.transaction.data.M2FormatUtils;
import com.ptuddd.cowallet.transaction.data.M2Transaction;
import com.ptuddd.cowallet.transaction.data.M2Wallet;
import com.ptuddd.cowallet.transaction.data.TransactionRepository;
import com.ptuddd.cowallet.transaction.form.TransactionFormActivity;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

public class TransactionListActivity extends AppCompatActivity {
    private ActivityTransactionListBinding binding;
    private TransactionRepository repository;
    private TransactionAdapter adapter;

    private final List<M2Wallet> wallets = new ArrayList<>();
    private final List<M2Category> categories = new ArrayList<>();

    private Date startDate;
    private Date endDate;
    private String selectedType;
    private String selectedWalletId;
    private String selectedCategoryId;
    private String searchQuery = "";
    private boolean isResetting = false;
    private int lastValidTimeChipId = R.id.chipTimeMonth;

    private final Handler searchHandler = new Handler(Looper.getMainLooper());
    private Runnable searchRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityTransactionListBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = new TransactionRepository(this);
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        adapter = new TransactionAdapter(tx -> {
            Intent intent = new Intent(this, TransactionFormActivity.class);
            intent.putExtra(NavConstants.EXTRA_TRANSACTION_ID, tx.id);
            startActivity(intent);
        });
        adapter.setGroupedByDate(true);
        binding.rvTransactions.setLayoutManager(new LinearLayoutManager(this));
        binding.rvTransactions.setAdapter(adapter);

        applyMonthRange();
        setupListeners();
        loadFilterData();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadTransactions();
    }

    @Override
    protected void onDestroy() {
        if (searchRunnable != null) {
            searchHandler.removeCallbacks(searchRunnable);
        }
        super.onDestroy();
    }

    private void setupListeners() {
        binding.fabAdd.setOnClickListener(v -> startActivity(new Intent(this, TransactionFormActivity.class)));

        binding.etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (isResetting) {
                    return;
                }
                if (searchRunnable != null) {
                    searchHandler.removeCallbacks(searchRunnable);
                }
                searchRunnable = () -> {
                    searchQuery = s != null ? s.toString() : "";
                    loadTransactions();
                };
                searchHandler.postDelayed(searchRunnable, 350);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        binding.chipGroupTime.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (isResetting || checkedIds.isEmpty()) {
                return;
            }
            int id = checkedIds.get(0);
            if (id == R.id.chipTimeToday) {
                lastValidTimeChipId = id;
                Date[] r = M2FormatUtils.getTodayRange();
                startDate = r[0];
                endDate = r[1];
                loadTransactions();
            } else if (id == R.id.chipTimeWeek) {
                lastValidTimeChipId = id;
                Date[] r = M2FormatUtils.getCurrentWeekRange();
                startDate = r[0];
                endDate = r[1];
                loadTransactions();
            } else if (id == R.id.chipTimeMonth) {
                lastValidTimeChipId = id;
                applyMonthRange();
                loadTransactions();
            } else if (id == R.id.chipTimeAll) {
                lastValidTimeChipId = id;
                startDate = null;
                endDate = null;
                loadTransactions();
            } else if (id == R.id.chipTimeCustom) {
                pickCustomRange();
            }
        });

        binding.chipGroupType.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (isResetting || checkedIds.isEmpty()) {
                return;
            }
            int id = checkedIds.get(0);
            if (id == R.id.chipTypeExpense) {
                selectedType = "EXPENSE";
            } else if (id == R.id.chipTypeIncome) {
                selectedType = "INCOME";
            } else {
                selectedType = null;
            }
            loadTransactions();
        });

        binding.btnFilterWallet.setOnClickListener(v -> showWalletFilterDialog());
        binding.btnFilterCategory.setOnClickListener(v -> showCategoryFilterDialog());
        binding.btnClearFilters.setOnClickListener(v -> resetFilters());
    }

    private void applyMonthRange() {
        Calendar now = Calendar.getInstance();
        Date[] r = M2FormatUtils.getMonthRange(now.get(Calendar.YEAR), now.get(Calendar.MONTH));
        startDate = r[0];
        endDate = r[1];
    }

    private void restoreLastTimeChip() {
        isResetting = true;
        binding.chipGroupTime.check(lastValidTimeChipId);
        isResetting = false;
    }

    private void pickCustomRange() {
        Calendar cal = Calendar.getInstance();
        final boolean[] firstConfirmed = {false};
        DatePickerDialog startDialog = new DatePickerDialog(this, (view, y1, m1, d1) -> {
            firstConfirmed[0] = true;
            Calendar start = Calendar.getInstance();
            start.set(y1, m1, d1);
            M2FormatUtils.setStartOfDay(start);

            final boolean[] secondConfirmed = {false};
            DatePickerDialog endDialog = new DatePickerDialog(this, (view2, y2, m2, d2) -> {
                secondConfirmed[0] = true;
                Calendar end = Calendar.getInstance();
                end.set(y2, m2, d2);
                M2FormatUtils.setEndOfDay(end);
                if (end.before(start)) {
                    Toast.makeText(this, "Ngày kết thúc phải sau ngày bắt đầu", Toast.LENGTH_SHORT).show();
                    restoreLastTimeChip();
                    return;
                }
                lastValidTimeChipId = R.id.chipTimeCustom;
                startDate = start.getTime();
                endDate = end.getTime();
                binding.chipTimeCustom.setText(M2FormatUtils.formatDisplayDate(startDate)
                        + " - " + M2FormatUtils.formatDisplayDate(endDate));
                loadTransactions();
            }, y1, m1, d1);
            endDialog.setOnDismissListener(d -> {
                if (!secondConfirmed[0]) {
                    restoreLastTimeChip();
                }
            });
            endDialog.show();
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
        startDialog.setOnDismissListener(d -> {
            if (!firstConfirmed[0]) {
                restoreLastTimeChip();
            }
        });
        startDialog.show();
    }

    private void showWalletFilterDialog() {
        String[] labels = new String[wallets.size() + 1];
        labels[0] = "Tất cả ví";
        int checked = 0;
        for (int i = 0; i < wallets.size(); i++) {
            labels[i + 1] = wallets.get(i).name;
            if (wallets.get(i).id.equals(selectedWalletId)) {
                checked = i + 1;
            }
        }
        new AlertDialog.Builder(this)
                .setTitle("Lọc theo ví")
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    if (which == 0) {
                        selectedWalletId = null;
                        binding.btnFilterWallet.setText("Ví: Tất cả");
                    } else {
                        M2Wallet w = wallets.get(which - 1);
                        selectedWalletId = w.id;
                        binding.btnFilterWallet.setText("Ví: " + w.name);
                    }
                    dialog.dismiss();
                    loadTransactions();
                })
                .show();
    }

    private void showCategoryFilterDialog() {
        String[] labels = new String[categories.size() + 1];
        labels[0] = "Tất cả danh mục";
        int checked = 0;
        for (int i = 0; i < categories.size(); i++) {
            labels[i + 1] = categories.get(i).name;
            if (categories.get(i).id.equals(selectedCategoryId)) {
                checked = i + 1;
            }
        }
        new AlertDialog.Builder(this)
                .setTitle("Lọc theo danh mục")
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    if (which == 0) {
                        selectedCategoryId = null;
                        binding.btnFilterCategory.setText("DM: Tất cả");
                    } else {
                        M2Category c = categories.get(which - 1);
                        selectedCategoryId = c.id;
                        binding.btnFilterCategory.setText("DM: " + c.name);
                    }
                    dialog.dismiss();
                    loadTransactions();
                })
                .show();
    }

    private void resetFilters() {
        isResetting = true;
        if (searchRunnable != null) {
            searchHandler.removeCallbacks(searchRunnable);
        }
        selectedType = null;
        selectedWalletId = null;
        selectedCategoryId = null;
        searchQuery = "";
        binding.etSearch.setText("");
        binding.chipTimeCustom.setText(R.string.m2_custom_range);
        lastValidTimeChipId = R.id.chipTimeMonth;
        binding.chipTimeMonth.setChecked(true);
        binding.chipTypeAll.setChecked(true);
        binding.btnFilterWallet.setText("Ví: Tất cả");
        binding.btnFilterCategory.setText("DM: Tất cả");
        applyMonthRange();
        isResetting = false;
        loadTransactions();
    }

    private void loadFilterData() {
        repository.getWallets(new TransactionRepository.DataCallback<List<M2Wallet>>() {
            @Override
            public void onSuccess(List<M2Wallet> data) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                wallets.clear();
                wallets.addAll(data);
            }

            @Override
            public void onError(String message) {
            }
        });

        repository.getCategories(null, new TransactionRepository.DataCallback<List<M2Category>>() {
            @Override
            public void onSuccess(List<M2Category> data) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                categories.clear();
                categories.addAll(data);
            }

            @Override
            public void onError(String message) {
            }
        });
    }

    private void loadTransactions() {
        binding.progressBar.setVisibility(View.VISIBLE);
        repository.getTransactions(startDate, endDate, selectedType, selectedWalletId,
                selectedCategoryId, searchQuery, null, new TransactionRepository.DataCallback<List<M2Transaction>>() {
                    @Override
                    public void onSuccess(List<M2Transaction> data) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        binding.progressBar.setVisibility(View.GONE);
                        adapter.submitList(data);
                        binding.tvEmpty.setVisibility(data.isEmpty() ? View.VISIBLE : View.GONE);

                        double income = 0;
                        double expense = 0;
                        for (M2Transaction tx : data) {
                            if ("INCOME".equals(tx.type)) {
                                income += tx.amount;
                            } else {
                                expense += tx.amount;
                            }
                        }
                        binding.tvSummaryIncome.setText("+" + M2FormatUtils.formatVnd(income));
                        binding.tvSummaryExpense.setText("-" + M2FormatUtils.formatVnd(expense));
                        binding.tvSummaryCount.setText(data.size() + " GD");
                    }

                    @Override
                    public void onError(String message) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        binding.progressBar.setVisibility(View.GONE);
                        Toast.makeText(TransactionListActivity.this, message, Toast.LENGTH_SHORT).show();
                    }
                });
    }
}
