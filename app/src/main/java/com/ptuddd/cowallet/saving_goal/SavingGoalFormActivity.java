package com.ptuddd.cowallet.saving_goal;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.ptuddd.cowallet.R;
import com.ptuddd.cowallet.auth.AuthValidator;
import com.ptuddd.cowallet.core.config.SupabaseConfig;
import com.ptuddd.cowallet.core.model.SavingGoal;
import com.ptuddd.cowallet.core.network.ResultCallback;
import com.ptuddd.cowallet.core.utils.CurrencyUtils;
import com.ptuddd.cowallet.core.utils.NavConstants;
import com.ptuddd.cowallet.databinding.ActivitySavingGoalFormBinding;
import com.ptuddd.cowallet.wallet.WalletUiHelper;

import java.util.Calendar;
import java.util.Locale;

public class SavingGoalFormActivity extends AppCompatActivity {

    private ActivitySavingGoalFormBinding binding;
    private SavingGoalRepository repository;
    private String editingGoalId;
    private String selectedIsoDeadline = "";
    private String selectedIconKey = SavingGoalIconStore.ICON_LAPTOP;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySavingGoalFormBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = new SavingGoalRepository(this);
        editingGoalId = getIntent().getStringExtra(NavConstants.EXTRA_SAVING_GOAL_ID);

        WalletUiHelper.attachThousandFormatter(binding.edtGoalTarget, this::updateProgressPreview);
        WalletUiHelper.attachThousandFormatter(binding.edtGoalCurrent, this::updateProgressPreview);
        setupListeners();
        updateIconSelectionUI();

        if (editingGoalId != null && !editingGoalId.isEmpty()) {
            binding.tvGoalFormTitle.setText(R.string.m1_goal_edit_title);
            binding.btnGoalDelete.setVisibility(View.VISIBLE);
            loadGoalDetail(editingGoalId);
        } else {
            binding.edtGoalCurrent.setText("0");
            updateProgressPreview();
        }
    }

    private void setupListeners() {
        binding.btnGoalBack.setOnClickListener(v -> finish());
        binding.tvGoalTopSave.setOnClickListener(v -> handleSave());
        binding.btnGoalSave.setOnClickListener(v -> handleSave());
        binding.btnGoalDelete.setOnClickListener(v -> confirmDelete());

        binding.edtGoalDeadline.setOnClickListener(v -> showDatePicker());
        binding.tilGoalDeadline.setEndIconOnClickListener(v -> showDatePicker());

        binding.iconOptionLaptop.setOnClickListener(v -> selectIcon(SavingGoalIconStore.ICON_LAPTOP));
        binding.iconOptionTravel.setOnClickListener(v -> selectIcon(SavingGoalIconStore.ICON_TRAVEL));
        binding.iconOptionHome.setOnClickListener(v -> selectIcon(SavingGoalIconStore.ICON_HOME));
        binding.iconOptionVehicle.setOnClickListener(v -> selectIcon(SavingGoalIconStore.ICON_VEHICLE));
        binding.iconOptionPiggy.setOnClickListener(v -> selectIcon(SavingGoalIconStore.ICON_PIGGY));
    }

    private void selectIcon(String iconKey) {
        selectedIconKey = iconKey;
        updateIconSelectionUI();
    }

    private void updateIconSelectionUI() {
        binding.iconOptionLaptop.setSelected(SavingGoalIconStore.ICON_LAPTOP.equals(selectedIconKey));
        binding.iconOptionTravel.setSelected(SavingGoalIconStore.ICON_TRAVEL.equals(selectedIconKey));
        binding.iconOptionHome.setSelected(SavingGoalIconStore.ICON_HOME.equals(selectedIconKey));
        binding.iconOptionVehicle.setSelected(SavingGoalIconStore.ICON_VEHICLE.equals(selectedIconKey));
        binding.iconOptionPiggy.setSelected(SavingGoalIconStore.ICON_PIGGY.equals(selectedIconKey));
    }

    private void updateProgressPreview() {
        String targetRaw = binding.edtGoalTarget.getText() != null
                ? binding.edtGoalTarget.getText().toString().trim() : "";
        String currentRaw = binding.edtGoalCurrent.getText() != null
                ? binding.edtGoalCurrent.getText().toString().trim() : "";

        long target = AuthValidator.parseAmount(targetRaw);
        long current = currentRaw.isEmpty() ? 0L : AuthValidator.parseAmount(currentRaw);
        if (current < 0L) {
            current = 0L;
        }

        if (target <= 0L) {
            binding.progressGoalPreview.setProgress(0);
            binding.progressGoalPreview.setIndicatorColor(ContextCompat.getColor(this, R.color.cw_gold));
            binding.tvGoalPreviewProgress.setText("Tiến độ hiện tại: 0%");
            return;
        }

        int percent = (int) Math.min(100L, (current * 100L) / target);
        long remaining = Math.max(0L, target - current);
        binding.progressGoalPreview.setProgress(percent);

        if (percent >= 100) {
            binding.progressGoalPreview.setIndicatorColor(ContextCompat.getColor(this, R.color.cw_income));
            binding.tvGoalPreviewProgress.setText("Tiến độ hiện tại: 100% (Đã hoàn thành!)");
        } else {
            binding.progressGoalPreview.setIndicatorColor(ContextCompat.getColor(this, R.color.cw_gold));
            binding.tvGoalPreviewProgress.setText(
                    "Tiến độ hiện tại: " + percent + "% (Còn thiếu " + CurrencyUtils.formatVnd(remaining) + ")"
            );
        }
    }

    private void showDatePicker() {
        Calendar calendar = Calendar.getInstance();
        if (selectedIsoDeadline.matches("^\\d{4}-\\d{2}-\\d{2}$")) {
            String[] parts = selectedIsoDeadline.split("-");
            calendar.set(
                    Integer.parseInt(parts[0]),
                    Integer.parseInt(parts[1]) - 1,
                    Integer.parseInt(parts[2])
            );
        }

        new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    selectedIsoDeadline = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth);
                    binding.edtGoalDeadline.setText(String.format(Locale.US, "%02d/%02d/%04d", dayOfMonth, month + 1, year));
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        ).show();
    }

    private void loadGoalDetail(String goalId) {
        setLoading(true);
        repository.getSavingGoalById(goalId, new ResultCallback<SavingGoal>() {
            @Override
            public void onSuccess(SavingGoal goal) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);
                bindGoal(goal);
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);
                Toast.makeText(SavingGoalFormActivity.this, message, Toast.LENGTH_LONG).show();
                finish();
            }
        });
    }

    private void bindGoal(SavingGoal goal) {
        binding.edtGoalName.setText(goal.name);
        binding.edtGoalTarget.setText(WalletUiHelper.formatGrouping(goal.targetAmount));
        binding.edtGoalCurrent.setText(WalletUiHelper.formatGrouping(goal.currentAmount));

        selectedIconKey = SavingGoalIconStore.getIconKey(this, goal.id, goal.name);
        updateIconSelectionUI();

        if (goal.deadline != null && !goal.deadline.trim().isEmpty()) {
            String iso = goal.deadline.length() >= 10 ? goal.deadline.substring(0, 10) : goal.deadline;
            selectedIsoDeadline = iso;
            String[] parts = iso.split("-");
            if (parts.length == 3) {
                binding.edtGoalDeadline.setText(parts[2] + "/" + parts[1] + "/" + parts[0]);
            } else {
                binding.edtGoalDeadline.setText(iso);
            }
        }
        updateProgressPreview();
    }

    private void handleSave() {
        binding.tilGoalName.setError(null);
        binding.tilGoalTarget.setError(null);
        binding.tilGoalCurrent.setError(null);

        String name = binding.edtGoalName.getText() != null
                ? binding.edtGoalName.getText().toString().trim() : "";
        String targetRaw = binding.edtGoalTarget.getText() != null
                ? binding.edtGoalTarget.getText().toString().trim() : "";
        String currentRaw = binding.edtGoalCurrent.getText() != null
                ? binding.edtGoalCurrent.getText().toString().trim() : "";

        if (!AuthValidator.isNonBlank(name)) {
            binding.tilGoalName.setError("Vui lòng nhập tên mục tiêu");
            return;
        }

        long targetAmount = AuthValidator.parseAmount(targetRaw);
        if (targetAmount <= 0L) {
            binding.tilGoalTarget.setError("Số tiền mục tiêu phải lớn hơn 0");
            return;
        }

        long currentAmount = currentRaw.isEmpty() ? 0L : AuthValidator.parseAmount(currentRaw);
        if (currentAmount < 0L) {
            binding.tilGoalCurrent.setError("Số tiền tích lũy không hợp lệ");
            return;
        }

        if (!SupabaseConfig.isConfigured()) {
            Toast.makeText(this, R.string.m1_error_supabase_config, Toast.LENGTH_LONG).show();
            return;
        }

        setLoading(true);
        ResultCallback<SavingGoal> callback = new ResultCallback<SavingGoal>() {
            @Override
            public void onSuccess(SavingGoal data) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);
                if (data != null && data.id != null) {
                    SavingGoalIconStore.saveIcon(SavingGoalFormActivity.this, data.id, selectedIconKey);
                } else if (editingGoalId != null && !editingGoalId.isEmpty()) {
                    SavingGoalIconStore.saveIcon(SavingGoalFormActivity.this, editingGoalId, selectedIconKey);
                }
                Toast.makeText(SavingGoalFormActivity.this, R.string.m1_goal_saved, Toast.LENGTH_SHORT).show();
                setResult(RESULT_OK);
                finish();
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);
                Toast.makeText(SavingGoalFormActivity.this, message, Toast.LENGTH_LONG).show();
            }
        };

        if (editingGoalId != null && !editingGoalId.isEmpty()) {
            repository.updateSavingGoal(editingGoalId, name, targetAmount, currentAmount, selectedIsoDeadline, callback);
        } else {
            repository.createSavingGoal(name, targetAmount, currentAmount, selectedIsoDeadline, callback);
        }
    }

    private void confirmDelete() {
        if (editingGoalId == null || editingGoalId.isEmpty()) {
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.m1_delete_goal_title)
                .setMessage(R.string.m1_delete_goal_message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.m1_btn_delete_goal, (dialog, which) -> executeDelete())
                .show();
    }

    private void executeDelete() {
        setLoading(true);
        repository.deleteSavingGoal(editingGoalId, new ResultCallback<Void>() {
            @Override
            public void onSuccess(Void data) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);
                SavingGoalIconStore.removeIcon(SavingGoalFormActivity.this, editingGoalId);
                Toast.makeText(SavingGoalFormActivity.this, R.string.m1_goal_deleted, Toast.LENGTH_SHORT).show();
                setResult(RESULT_OK);
                finish();
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);
                Toast.makeText(SavingGoalFormActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setLoading(boolean loading) {
        binding.btnGoalSave.setEnabled(!loading);
        binding.tvGoalTopSave.setEnabled(!loading);
        binding.btnGoalDelete.setEnabled(!loading);
        binding.progressGoalForm.setVisibility(loading ? View.VISIBLE : View.GONE);
    }
}
