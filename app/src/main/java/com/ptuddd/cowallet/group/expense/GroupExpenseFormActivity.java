package com.ptuddd.cowallet.group.expense;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.ptuddd.cowallet.R;
import com.ptuddd.cowallet.core.model.GroupExpense;
import com.ptuddd.cowallet.core.model.GroupExpenseSplit;
import com.ptuddd.cowallet.core.model.GroupMember;
import com.ptuddd.cowallet.core.model.UserProfile;
import com.ptuddd.cowallet.core.model.Wallet;
import com.ptuddd.cowallet.core.session.SessionManager;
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
    private String editingPaidBy;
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
        editingPaidBy = getIntent().getStringExtra("expense_paid_by");
        String editingSplitType = getIntent().getStringExtra("expense_split_type");

        repository = new GroupRepository(this);
        api = repository.getApi();
        adapter = new SplitMemberAdapter();

        binding.rvSplitMembers.setLayoutManager(new LinearLayoutManager(this));
        binding.rvSplitMembers.setAdapter(adapter);
        binding.btnBack.setOnClickListener(v -> finish());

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

        if (editingExpenseId != null) {
            binding.etExpenseTitle.setText(getIntent().getStringExtra("expense_title"));
            long amt = getIntent().getLongExtra("expense_amount", 0);
            if (amt > 0) binding.etExpenseAmount.setText(String.valueOf(amt));
            binding.etNote.setText(getIntent().getStringExtra("expense_note"));
            binding.btnSaveExpense.setText("CẬP NHẬT KHOẢN CHI");
            binding.btnDeleteExpense.setVisibility(View.VISIBLE);
            binding.btnDeleteExpense.setOnClickListener(v -> confirmDeleteExpense());

            if ("EXACT".equals(editingSplitType)) {
                binding.toggleSplitMode.check(R.id.btnSplitExact);
            } else if ("PERCENT".equals(editingSplitType)) {
                binding.toggleSplitMode.check(R.id.btnSplitPercent);
            } else {
                binding.toggleSplitMode.check(R.id.btnSplitEqual);
            }
        }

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
                        int selectedPayerIdx = 0;
                        for (int i = 0; i < members.size(); i++) {
                            GroupMember m = members.get(i);
                            names.add(GroupRepository.displayName(profiles, m.userId));
                            if (editingPaidBy != null && editingPaidBy.equals(m.userId)) {
                                selectedPayerIdx = i;
                            }
                        }
                        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(
                                GroupExpenseFormActivity.this,
                                android.R.layout.simple_spinner_dropdown_item, names);
                        binding.spinnerPaidBy.setAdapter(spinnerAdapter);
                        binding.spinnerPaidBy.setSelection(selectedPayerIdx);

                        if (editingExpenseId != null) {
                            loadExistingSplits();
                        }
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

    private void loadExistingSplits() {
        api.getGroupExpenseSplits("eq." + editingExpenseId).enqueue(new Callback<List<GroupExpenseSplit>>() {
            @Override
            public void onResponse(Call<List<GroupExpenseSplit>> call, Response<List<GroupExpenseSplit>> response) {
                if (isFinishing() || isDestroyed() || !response.isSuccessful() || response.body() == null) return;
                Map<String, GroupExpenseSplit> splitMap = new HashMap<>();
                for (GroupExpenseSplit s : response.body()) {
                    splitMap.put(s.userId, s);
                }
                for (SplitMemberAdapter.MemberSplitItem item : adapter.getItems()) {
                    GroupExpenseSplit existing = splitMap.get(item.userId);
                    if (existing != null) {
                        item.selected = true;
                        item.inputValue = "PERCENT".equals(splitMode) ? existing.percent : existing.owedAmount;
                    } else {
                        item.selected = false;
                        item.inputValue = 0;
                    }
                }
                adapter.notifyDataSetChanged();
            }

            @Override public void onFailure(Call<List<GroupExpenseSplit>> call, Throwable t) {}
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

        String myUserId = SessionManager.getInstance(this).getUserId();
        long myOwedAmount = 0;
        List<Map<String, Object>> splitPayloads = new ArrayList<>();

        if ("EQUAL".equals(splitMode)) {
            long base = totalAmount / selected.size();
            long rem = totalAmount % selected.size();
            double pct = 100.0 / selected.size();
            for (int i = 0; i < selected.size(); i++) {
                long owed = base + (i == 0 ? rem : 0);
                if (selected.get(i).userId.equals(myUserId)) myOwedAmount = owed;
                Map<String, Object> sp = new HashMap<>();
                sp.put("user_id", selected.get(i).userId);
                sp.put("owed_amount", owed);
                sp.put("percent", pct);
                splitPayloads.add(sp);
            }
        } else if ("EXACT".equals(splitMode)) {
            long sum = 0;
            for (SplitMemberAdapter.MemberSplitItem item : selected) {
                long amt = Math.round(item.inputValue);
                sum += amt;
                if (item.userId.equals(myUserId)) myOwedAmount = amt;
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
                owed = Math.max(0, owed);
                allocated += owed;
                if (item.userId.equals(myUserId)) myOwedAmount = owed;
                Map<String, Object> sp = new HashMap<>();
                sp.put("user_id", item.userId);
                sp.put("owed_amount", owed);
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
        long finalMyOwed = myOwedAmount;

        if (editingExpenseId != null) {
            api.updateGroupExpense("eq." + editingExpenseId, expenseBody).enqueue(new Callback<Void>() {
                @Override
                public void onResponse(Call<Void> call, Response<Void> response) {
                    if (response.isSuccessful()) {
                        api.deleteGroupExpenseSplits("eq." + editingExpenseId).enqueue(new Callback<Void>() {
                            @Override
                            public void onResponse(Call<Void> c2, Response<Void> r2) {
                                saveSplits(editingExpenseId, splitPayloads, false, title, finalMyOwed);
                            }

                            @Override public void onFailure(Call<Void> c2, Throwable t) { resetSaving(); }
                        });
                    } else {
                        resetSaving();
                        Toast.makeText(GroupExpenseFormActivity.this, "Lỗi cập nhật (" + response.code() + ")", Toast.LENGTH_SHORT).show();
                    }
                }

                @Override public void onFailure(Call<Void> call, Throwable t) { resetSaving(); }
            });
        } else {
            api.createGroupExpense("return=representation", expenseBody).enqueue(new Callback<List<GroupExpense>>() {
                @Override
                public void onResponse(Call<List<GroupExpense>> call, Response<List<GroupExpense>> response) {
                    if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                        String expenseId = response.body().get(0).id;
                        saveSplits(expenseId, splitPayloads, true, title, finalMyOwed);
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

    private void saveSplits(String expenseId, List<Map<String, Object>> splitPayloads, boolean rollbackOnFail, String title, long myOwed) {
        for (Map<String, Object> sp : splitPayloads) {
            sp.put("expense_id", expenseId);
        }
        api.createGroupExpenseSplits("return=minimal", splitPayloads).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (isFinishing() || isDestroyed()) return;
                if (response.isSuccessful()) {
                    if (binding.cbSyncPersonal.isChecked() && myOwed > 0) {
                        syncToPersonalWallet(title, myOwed);
                    } else {
                        Toast.makeText(GroupExpenseFormActivity.this, "Đã lưu khoản chi chung!", Toast.LENGTH_SHORT).show();
                        finish();
                    }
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

    private void syncToPersonalWallet(String title, long myOwed) {
        String userId = SessionManager.getInstance(this).getUserId();
        api.getUserWallets("eq." + userId).enqueue(new Callback<List<Wallet>>() {
            @Override
            public void onResponse(Call<List<Wallet>> call, Response<List<Wallet>> response) {
                if (isFinishing() || isDestroyed()) return;
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    String walletId = response.body().get(0).id;
                    Map<String, Object> rpc = new HashMap<>();
                    rpc.put("p_wallet_id", walletId);
                    rpc.put("p_type", "EXPENSE");
                    rpc.put("p_amount", myOwed);
                    rpc.put("p_note", "[Nhóm] " + title);
                    api.upsertTransactionWithWallet(rpc).enqueue(new Callback<Void>() {
                        @Override
                        public void onResponse(Call<Void> c2, Response<Void> r2) {
                            if (isFinishing() || isDestroyed()) return;
                            Toast.makeText(GroupExpenseFormActivity.this, "Đã lưu & đồng bộ về sổ cá nhân!", Toast.LENGTH_SHORT).show();
                            finish();
                        }

                        @Override
                        public void onFailure(Call<Void> c2, Throwable t) {
                            if (!isFinishing() && !isDestroyed()) finish();
                        }
                    });
                } else {
                    Toast.makeText(GroupExpenseFormActivity.this, "Đã lưu khoản chi (chưa có ví cá nhân để đồng bộ)", Toast.LENGTH_SHORT).show();
                    finish();
                }
            }

            @Override
            public void onFailure(Call<List<Wallet>> call, Throwable t) {
                if (!isFinishing() && !isDestroyed()) finish();
            }
        });
    }

    private void resetSaving() {
        isSaving = false;
        if (binding != null) binding.btnSaveExpense.setEnabled(true);
    }
}
