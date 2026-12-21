package com.ptuddd.cowallet.transaction.form;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.ptuddd.cowallet.R;
import com.ptuddd.cowallet.core.utils.NavConstants;
import com.ptuddd.cowallet.databinding.ActivityTransactionFormBinding;
import com.ptuddd.cowallet.transaction.data.M2Category;
import com.ptuddd.cowallet.transaction.data.M2FormatUtils;
import com.ptuddd.cowallet.transaction.data.M2Transaction;
import com.ptuddd.cowallet.transaction.data.M2Wallet;
import com.ptuddd.cowallet.transaction.data.TransactionRepository;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class TransactionFormActivity extends AppCompatActivity {
    private ActivityTransactionFormBinding binding;
    private TransactionRepository repository;

    private String editingId;
    private String originalWalletId;
    private String originalType;
    private double originalAmount = 0;
    private String currentType = "EXPENSE";
    private String selectedCategoryId;
    private String selectedWalletId;
    private final Calendar selectedCalendar = Calendar.getInstance();

    private final List<M2Wallet> wallets = new ArrayList<>();
    private final List<M2Category> allCategories = new ArrayList<>();
    private final List<M2Category> filteredCategories = new ArrayList<>();

    private boolean isBindingExisting = false;
    private boolean isFormattingAmount = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityTransactionFormBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = new TransactionRepository(this);
        editingId = getIntent().getStringExtra(NavConstants.EXTRA_TRANSACTION_ID);

        String defaultIso = getIntent().getStringExtra(NavConstants.EXTRA_SELECTED_DATE);
        if (defaultIso != null && !defaultIso.isEmpty()) {
            selectedCalendar.setTime(M2FormatUtils.parseIso(defaultIso));
        }

        binding.btnClose.setOnClickListener(v -> finish());
        if (editingId != null && !editingId.isEmpty()) {
            binding.tvToolbarTitle.setText(R.string.m2_transaction_form_edit);
            binding.btnSave.setText("CẬP NHẬT GIAO DỊCH");
            binding.btnDelete.setVisibility(View.VISIBLE);
        }

        updateDateTimeField();
        updateTypeUi();
        setupListeners();
        loadInitialData();
    }

    private void setupListeners() {
        binding.tabTypeExpense.setOnClickListener(v -> switchType("EXPENSE"));
        binding.tabTypeIncome.setOnClickListener(v -> switchType("INCOME"));

        binding.etAmount.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (isFormattingAmount) return;
                binding.tvAmountError.setVisibility(View.GONE);
                String digits = s.toString().replaceAll("[^0-9]", "");
                if (digits.isEmpty()) return;
                isFormattingAmount = true;
                try {
                    long val = Long.parseLong(digits);
                    String formatted = new DecimalFormat("#,###").format(val).replace(",", ".");
                    binding.etAmount.setText(formatted);
                    binding.etAmount.setSelection(formatted.length());
                } catch (NumberFormatException ignored) {
                }
                isFormattingAmount = false;
            }
        });

        binding.actCategory.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < filteredCategories.size()) {
                selectedCategoryId = filteredCategories.get(position).id;
            }
        });

        binding.actWallet.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < wallets.size()) {
                selectedWalletId = wallets.get(position).id;
            }
        });

        binding.etDateTime.setOnClickListener(v -> openDateTimePicker());
        binding.btnTopSave.setOnClickListener(v -> submitForm());
        binding.btnSave.setOnClickListener(v -> submitForm());
        binding.btnDelete.setOnClickListener(v -> confirmDelete());
    }

    private void switchType(String newType) {
        if (currentType.equals(newType)) return;
        currentType = newType;
        if (!isBindingExisting) {
            selectedCategoryId = null;
        }
        updateTypeUi();
        bindCategoryDropdown();
    }

    private void updateTypeUi() {
        boolean isExpense = "EXPENSE".equals(currentType);
        int activeText = ContextCompat.getColor(this, R.color.cw_on_primary);
        int inactiveText = ContextCompat.getColor(this, R.color.cw_text_secondary);
        int amountColor = ContextCompat.getColor(this, isExpense ? R.color.cw_primary : R.color.cw_income);

        binding.tabTypeExpense.setBackgroundResource(isExpense ? R.drawable.bg_analytics_tab_selected : 0);
        binding.tabTypeExpense.setTextColor(isExpense ? activeText : inactiveText);
        binding.tabTypeExpense.setTypeface(null, isExpense ? Typeface.BOLD : Typeface.NORMAL);

        binding.tabTypeIncome.setBackgroundResource(!isExpense ? R.drawable.bg_analytics_tab_selected : 0);
        binding.tabTypeIncome.setTextColor(!isExpense ? activeText : inactiveText);
        binding.tabTypeIncome.setTypeface(null, !isExpense ? Typeface.BOLD : Typeface.NORMAL);

        binding.etAmount.setTextColor(amountColor);
        binding.tvCurrencyUnit.setTextColor(amountColor);
    }

    private void openDateTimePicker() {
        new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    selectedCalendar.set(Calendar.YEAR, year);
                    selectedCalendar.set(Calendar.MONTH, month);
                    selectedCalendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                    updateDateTimeField();
                    new TimePickerDialog(
                            this,
                            (tView, hourOfDay, minute) -> {
                                selectedCalendar.set(Calendar.HOUR_OF_DAY, hourOfDay);
                                selectedCalendar.set(Calendar.MINUTE, minute);
                                updateDateTimeField();
                            },
                            selectedCalendar.get(Calendar.HOUR_OF_DAY),
                            selectedCalendar.get(Calendar.MINUTE),
                            true
                    ).show();
                },
                selectedCalendar.get(Calendar.YEAR),
                selectedCalendar.get(Calendar.MONTH),
                selectedCalendar.get(Calendar.DAY_OF_MONTH)
        ).show();
    }

    private void updateDateTimeField() {
        String text = M2FormatUtils.formatDisplayDate(selectedCalendar.getTime())
                + " — " + M2FormatUtils.formatDisplayTime(selectedCalendar.getTime());
        binding.etDateTime.setText(text);
    }

    private void loadInitialData() {
        binding.progressBar.setVisibility(View.VISIBLE);
        repository.getWallets(new TransactionRepository.DataCallback<List<M2Wallet>>() {
            @Override
            public void onSuccess(List<M2Wallet> data) {
                if (isFinishing() || isDestroyed()) return;
                wallets.clear();
                wallets.addAll(data);
                bindWalletDropdown();

                repository.getCategories(null, new TransactionRepository.DataCallback<List<M2Category>>() {
                    @Override
                    public void onSuccess(List<M2Category> catData) {
                        if (isFinishing() || isDestroyed()) return;
                        allCategories.clear();
                        allCategories.addAll(catData);
                        bindCategoryDropdown();

                        if (editingId != null && !editingId.isEmpty()) {
                            loadTransactionForEdit();
                        } else {
                            binding.progressBar.setVisibility(View.GONE);
                        }
                    }

                    @Override
                    public void onError(String message) {
                        if (isFinishing() || isDestroyed()) return;
                        binding.progressBar.setVisibility(View.GONE);
                        Toast.makeText(TransactionFormActivity.this, message, Toast.LENGTH_SHORT).show();
                    }
                });
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) return;
                binding.progressBar.setVisibility(View.GONE);
                Toast.makeText(TransactionFormActivity.this, message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadTransactionForEdit() {
        repository.getTransactionById(editingId, new TransactionRepository.DataCallback<M2Transaction>() {
            @Override
            public void onSuccess(M2Transaction tx) {
                if (isFinishing() || isDestroyed()) return;
                binding.progressBar.setVisibility(View.GONE);
                isBindingExisting = true;
                currentType = "INCOME".equals(tx.type) ? "INCOME" : "EXPENSE";
                originalType = currentType;
                originalWalletId = tx.walletId;
                originalAmount = tx.amount;
                selectedCategoryId = tx.categoryId;
                selectedWalletId = tx.walletId;

                updateTypeUi();
                long rounded = Math.round(tx.amount);
                binding.etAmount.setText(String.valueOf(rounded));
                binding.etNote.setText(tx.note != null ? tx.note : "");
                selectedCalendar.setTime(M2FormatUtils.parseIso(tx.transactionDate));
                updateDateTimeField();

                bindWalletDropdown();
                bindCategoryDropdown();
                isBindingExisting = false;
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) return;
                binding.progressBar.setVisibility(View.GONE);
                Toast.makeText(TransactionFormActivity.this, message, Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    private void bindWalletDropdown() {
        ArrayAdapter<M2Wallet> walletAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_dropdown_item_1line, wallets);
        binding.actWallet.setAdapter(walletAdapter);
        if (wallets.isEmpty()) {
            binding.actWallet.setText("", false);
            return;
        }
        M2Wallet selected = null;
        if (selectedWalletId != null) {
            for (M2Wallet w : wallets) {
                if (w.id.equals(selectedWalletId)) {
                    selected = w;
                    break;
                }
            }
        }
        if (selected == null) {
            selected = wallets.get(0);
            selectedWalletId = selected.id;
        }
        binding.actWallet.setText(selected.toString(), false);
    }

    private void bindCategoryDropdown() {
        filteredCategories.clear();
        for (M2Category c : allCategories) {
            if (currentType.equals(c.type)) {
                filteredCategories.add(c);
            }
        }
        ArrayAdapter<M2Category> catAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_dropdown_item_1line, filteredCategories);
        binding.actCategory.setAdapter(catAdapter);
        if (filteredCategories.isEmpty()) {
            binding.actCategory.setText("", false);
            return;
        }
        M2Category selected = null;
        if (selectedCategoryId != null) {
            for (M2Category c : filteredCategories) {
                if (c.id.equals(selectedCategoryId)) {
                    selected = c;
                    break;
                }
            }
        }
        if (selected == null) {
            selected = filteredCategories.get(0);
            selectedCategoryId = selected.id;
        }
        binding.actCategory.setText(selected.name, false);
    }

    private void submitForm() {
        if (wallets.isEmpty() || selectedWalletId == null) {
            Toast.makeText(this, "Bạn chưa có ví nào. Hãy tạo ví ở tab Ví tiền trước.", Toast.LENGTH_LONG).show();
            return;
        }

        String digits = binding.etAmount.getText() != null
                ? binding.etAmount.getText().toString().replaceAll("[^0-9]", "")
                : "";
        long amount;
        try {
            amount = Long.parseLong(digits);
        } catch (NumberFormatException e) {
            binding.tvAmountError.setText("Vui lòng nhập số tiền hợp lệ");
            binding.tvAmountError.setVisibility(View.VISIBLE);
            return;
        }
        if (amount <= 0) {
            binding.tvAmountError.setText("Số tiền phải lớn hơn 0");
            binding.tvAmountError.setVisibility(View.VISIBLE);
            return;
        }
        binding.tvAmountError.setVisibility(View.GONE);

        String note = binding.etNote.getText() != null ? binding.etNote.getText().toString() : "";

        if ("EXPENSE".equals(currentType)) {
            M2Wallet selectedWallet = null;
            for (M2Wallet w : wallets) {
                if (w.id != null && w.id.equals(selectedWalletId)) {
                    selectedWallet = w;
                    break;
                }
            }
            if (selectedWallet != null) {
                double available = selectedWallet.balance;
                if (editingId != null && selectedWallet.id.equals(originalWalletId)) {
                    available += "EXPENSE".equals(originalType) ? originalAmount : -originalAmount;
                }
                if (amount > available) {
                    new AlertDialog.Builder(this)
                            .setTitle("Cảnh báo vượt số dư ví")
                            .setMessage("Số tiền chi (" + M2FormatUtils.formatVnd(amount)
                                    + ") vượt quá số dư hiện tại của ví " + selectedWallet.name
                                    + " (" + M2FormatUtils.formatVnd(available) + "). Bạn vẫn muốn lưu?")
                            .setPositiveButton("Vẫn lưu", (d, w) -> performSave(amount, note))
                            .setNegativeButton("Hủy", null)
                            .show();
                    return;
                }
            }
        }

        performSave(amount, note);
    }

    private void performSave(double amount, String note) {
        binding.btnSave.setEnabled(false);
        binding.btnTopSave.setEnabled(false);
        binding.progressBar.setVisibility(View.VISIBLE);

        repository.upsertTransaction(
                editingId,
                selectedWalletId,
                selectedCategoryId,
                currentType,
                amount,
                note,
                selectedCalendar.getTime(),
                new TransactionRepository.DataCallback<Void>() {
                    @Override
                    public void onSuccess(Void data) {
                        if (isFinishing() || isDestroyed()) return;
                        Toast.makeText(TransactionFormActivity.this, "Đã lưu giao dịch", Toast.LENGTH_SHORT).show();
                        finish();
                    }

                    @Override
                    public void onError(String message) {
                        if (isFinishing() || isDestroyed()) return;
                        binding.btnSave.setEnabled(true);
                        binding.btnTopSave.setEnabled(true);
                        binding.progressBar.setVisibility(View.GONE);
                        Toast.makeText(TransactionFormActivity.this, message, Toast.LENGTH_SHORT).show();
                    }
                }
        );
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle("Xóa giao dịch")
                .setMessage("Giao dịch sẽ bị xóa và số dư ví sẽ được hoàn lại. Bạn chắc chắn?")
                .setPositiveButton("Xóa", (dialog, which) -> executeDelete())
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void executeDelete() {
        binding.btnDelete.setEnabled(false);
        binding.progressBar.setVisibility(View.VISIBLE);
        repository.deleteTransaction(editingId, new TransactionRepository.DataCallback<Void>() {
            @Override
            public void onSuccess(Void data) {
                if (isFinishing() || isDestroyed()) return;
                Toast.makeText(TransactionFormActivity.this, "Đã xóa giao dịch", Toast.LENGTH_SHORT).show();
                finish();
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) return;
                binding.btnDelete.setEnabled(true);
                binding.progressBar.setVisibility(View.GONE);
                Toast.makeText(TransactionFormActivity.this, message, Toast.LENGTH_SHORT).show();
            }
        });
    }
}
