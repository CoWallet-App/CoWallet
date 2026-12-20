package com.ptuddd.cowallet.group.expense;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.ptuddd.cowallet.R;
import com.ptuddd.cowallet.core.model.GroupExpense;
import com.ptuddd.cowallet.core.model.GroupMember;
import com.ptuddd.cowallet.core.model.UserProfile;
import com.ptuddd.cowallet.core.utils.NavConstants;
import com.ptuddd.cowallet.databinding.ActivityGroupExpenseFormBinding;
import com.ptuddd.cowallet.group.GroupApi;
import com.ptuddd.cowallet.group.list.GroupRepository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class GroupExpenseFormActivity extends AppCompatActivity {

    private ActivityGroupExpenseFormBinding binding;
    private GroupRepository repository;
    private GroupApi api;
    private SplitMemberAdapter adapter;
    private String groupId;
    private String editingExpenseId;
    private String splitMode = "EQUAL";
    private boolean isSaving = false;
    private final List<GroupMember> members = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityGroupExpenseFormBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        groupId = getIntent().getStringExtra(NavConstants.EXTRA_GROUP_ID);
        editingExpenseId = getIntent().getStringExtra("expense_id");
        repository = new GroupRepository(this);
        api = repository.getApi();
        adapter = new SplitMemberAdapter();

        binding.rvSplitMembers.setLayoutManager(new LinearLayoutManager(this));
        binding.rvSplitMembers.setAdapter(adapter);
        binding.btnBack.setOnClickListener(v -> finish());

        if (editingExpenseId != null) {
            binding.etExpenseTitle.setText(getIntent().getStringExtra("expense_title"));
            long amt = getIntent().getLongExtra("expense_amount", 0);
            if (amt > 0) binding.etExpenseAmount.setText(String.valueOf(amt));
            binding.etNote.setText(getIntent().getStringExtra("expense_note"));
            binding.btnSaveExpense.setText("CẬP NHẬT KHOẢN CHI");
            binding.btnSaveExpense.setOnLongClickListener(v -> {
                confirmDeleteExpense();
                return true;
            });
        }

        binding.toggleSplitMode.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            if (checkedId == R.id.btnSplitEqual) {
                splitMode = "EQUAL";
                binding.tvSplitSummary.setText("Chia đều cho thành viên đã chọn");
            } else if (checkedId == R.id.btnSplitExact) {
                splitMode = "EXACT";
                binding.tvSplitSummary.setText("Nhập số tiền cụ thể cho từng người");
            } else if (checkedId == R.id.btnSplitPercent) {
                splitMode = "PERCENT";
                binding.tvSplitSummary.setText("Nhập phần trăm (%) — tổng phải bằng 100%");
            }
            adapter.setSplitMode(splitMode);
        });

        binding.btnSaveExpense.setOnClickListener(v -> saveExpense());
        loadMembers();
    }

    private void confirmDeleteExpense() {
        new AlertDialog.Builder(this)
                .setTitle("Xóa khoản chi")
                .setMessage("Bạn chắc chắn muốn xóa khoản chi này?")
                .setPositiveButton("Xóa", (d, w) -> api.deleteGroupExpense("eq." + editingExpenseId).enqueue(new Callback<Void>() {
                    @Override
                    public void onResponse(Call<Void> call, Response<Void> response) {
                        if (isFinishing() || isDestroyed()) return;
                        Toast.makeText(GroupExpenseFormActivity.this, "Đã xóa khoản chi", Toast.LENGTH_SHORT).show();
                        finish();
                    }

                    @Override public void onFailure(Call<Void> call, Throwable t) {}
                }))
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void loadMembers() {
        if (groupId == null) return;
        repository.fetchGroupMembers(groupId, new GroupRepository.RepoCallback<List<GroupMember>>() {
            @Override
            public void onSuccess(List<GroupMember> data) {
                members.clear();
                members.addAll(data);
                List<String> ids = new ArrayList<>();
                for (GroupMember m : members) ids.add(m.userId);
                repository.fetchProfilesMap(ids, new GroupRepository.RepoCallback<Map<String, UserProfile>>() {
                    @Override
                    public void onSuccess(Map<String, UserProfile> profiles) {
                        if (isFinishing() || isDestroyed()) return;
                        adapter.setMembers(members, profiles);
                        List<String> names = new ArrayList<>();
                        for (GroupMember m : members) {
                            names.add(GroupRepository.displayName(profiles, m.userId));
                        }
                        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(
                                GroupExpenseFormActivity.this,
                                android.R.layout.simple_spinner_dropdown_item, names);
                        binding.spinnerPaidBy.setAdapter(spinnerAdapter);
                    }

                    @Override public void onError(String message) {}
                });
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) return;
                Toast.makeText(GroupExpenseFormActivity.this, message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void saveExpense() {
        if (isSaving) return;
        String title = binding.etExpenseTitle.getText() != null
                ? binding.etExpenseTitle.getText().toString().trim() : "";
        String amountStr = binding.etExpenseAmount.getText() != null
                ? binding.etExpenseAmount.getText().toString().trim() : "";

        if (TextUtils.isEmpty(title) || TextUtils.isEmpty(amountStr)) {
            Toast.makeText(this, "Vui lòng nhập tên khoản chi và số tiền", Toast.LENGTH_SHORT).show();
            return;
        }
        long totalAmount;
        try {
            totalAmount = Long.parseLong(amountStr);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Số tiền không hợp lệ", Toast.LENGTH_SHORT).show();
            return;
        }
        if (totalAmount <= 0 || members.isEmpty()) {
            Toast.makeText(this, "Số tiền phải > 0", Toast.LENGTH_SHORT).show();
            return;
        }

        List<SplitMemberAdapter.MemberSplitItem> selected = new ArrayList<>();
        for (SplitMemberAdapter.MemberSplitItem item : adapter.getItems()) {
            if (item.selected) selected.add(item);
        }
        if (selected.isEmpty()) {
            Toast.makeText(this, "Chọn ít nhất 1 thành viên để chia tiền", Toast.LENGTH_SHORT).show();
            return;
        }

        List<Map<String, Object>> splitPayloads = new ArrayList<>();
        if ("EQUAL".equals(splitMode)) {
            long base = totalAmount / selected.size();
            long rem = totalAmount % selected.size();
            double pct = 100.0 / selected.size();
            for (int i = 0; i < selected.size(); i++) {
                Map<String, Object> sp = new HashMap<>();
                sp.put("user_id", selected.get(i).userId);
                sp.put("owed_amount", base + (i == 0 ? rem : 0));
                sp.put("percent", pct);
                splitPayloads.add(sp);
            }
        } else if ("EXACT".equals(splitMode)) {
            long sum = 0;
            for (SplitMemberAdapter.MemberSplitItem item : selected) {
                long amt = Math.round(item.inputValue);
                sum += amt;
                Map<String, Object> sp = new HashMap<>();
                sp.put("user_id", item.userId);
                sp.put("owed_amount", amt);
                sp.put("percent", (amt * 100.0) / totalAmount);
                splitPayloads.add(sp);
            }
            if (sum != totalAmount) {
                Toast.makeText(this, "Tổng tiền chia (" + sum + ") chưa khớp hóa đơn (" + totalAmount + ")", Toast.LENGTH_SHORT).show();
                return;
            }
        } else {
            double pctSum = 0;
            long allocated = 0;
            for (int i = 0; i < selected.size(); i++) {
                SplitMemberAdapter.MemberSplitItem item = selected.get(i);
                pctSum += item.inputValue;
                long owed = (i == selected.size() - 1)
                        ? (totalAmount - allocated)
                        : Math.round((totalAmount * item.inputValue) / 100.0);
                allocated += owed;
                Map<String, Object> sp = new HashMap<>();
                sp.put("user_id", item.userId);
                sp.put("owed_amount", Math.max(0, owed));
                sp.put("percent", item.inputValue);
                splitPayloads.add(sp);
            }
            if (Math.abs(pctSum - 100.0) > 0.05) {
                Toast.makeText(this, "Tổng phần trăm phải bằng 100% (hiện tại: " + pctSum + "%)", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        int payerIdx = Math.max(0, binding.spinnerPaidBy.getSelectedItemPosition());
        String paidBy = members.get(payerIdx).userId;
        String note = binding.etNote.getText() != null ? binding.etNote.getText().toString().trim() : "";

        Map<String, Object> expenseBody = new HashMap<>();
        expenseBody.put("group_id", groupId);
        expenseBody.put("paid_by", paidBy);
        expenseBody.put("title", title);
        expenseBody.put("total_amount", totalAmount);
        expenseBody.put("split_type", splitMode);
        expenseBody.put("note", note);

        isSaving = true;
        binding.btnSaveExpense.setEnabled(false);

        if (editingExpenseId != null) {
            api.updateGroupExpense("eq." + editingExpenseId, expenseBody).enqueue(new Callback<Void>() {
                @Override
                public void onResponse(Call<Void> call, Response<Void> response) {
                    if (response.isSuccessful()) {
                        api.deleteGroupExpenseSplits("eq." + editingExpenseId).enqueue(new Callback<Void>() {
                            @Override
                            public void onResponse(Call<Void> c2, Response<Void> r2) {
                                saveSplits(editingExpenseId, splitPayloads, false);
                            }

                            @Override
                            public void onFailure(Call<Void> c2, Throwable t) {
                                resetSaving();
                            }
                        });
                    } else {
                        resetSaving();
                        Toast.makeText(GroupExpenseFormActivity.this, "Lỗi cập nhật (" + response.code() + ")", Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onFailure(Call<Void> call, Throwable t) {
                    resetSaving();
                }
            });
        } else {
            api.createGroupExpense("return=representation", expenseBody).enqueue(new Callback<List<GroupExpense>>() {
                @Override
                public void onResponse(Call<List<GroupExpense>> call, Response<List<GroupExpense>> response) {
                    if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                        String expenseId = response.body().get(0).id;
                        saveSplits(expenseId, splitPayloads, true);
                    } else {
                        resetSaving();
                        Toast.makeText(GroupExpenseFormActivity.this, "Lỗi lưu khoản chi (" + response.code() + ")", Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onFailure(Call<List<GroupExpense>> call, Throwable t) {
                    resetSaving();
                    Toast.makeText(GroupExpenseFormActivity.this, "Lỗi kết nối: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    private void saveSplits(String expenseId, List<Map<String, Object>> splitPayloads, boolean rollbackOnFail) {
        for (Map<String, Object> sp : splitPayloads) {
            sp.put("expense_id", expenseId);
        }
        api.createGroupExpenseSplits("return=minimal", splitPayloads).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (isFinishing() || isDestroyed()) return;
                if (response.isSuccessful()) {
                    Toast.makeText(GroupExpenseFormActivity.this, "Đã lưu khoản chi chung!", Toast.LENGTH_SHORT).show();
                    finish();
                } else {
                    if (rollbackOnFail) api.deleteGroupExpense("eq." + expenseId).enqueue(new Callback<Void>() {
                        @Override public void onResponse(Call<Void> c, Response<Void> r) {}
                        @Override public void onFailure(Call<Void> c, Throwable t) {}
                    });
                    resetSaving();
                    Toast.makeText(GroupExpenseFormActivity.this, "Lỗi lưu chi tiết chia tiền (" + response.code() + ")", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                if (isFinishing() || isDestroyed()) return;
                resetSaving();
                Toast.makeText(GroupExpenseFormActivity.this, "Lỗi kết nối: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void resetSaving() {
        isSaving = false;
        if (binding != null) binding.btnSaveExpense.setEnabled(true);
    }
}
