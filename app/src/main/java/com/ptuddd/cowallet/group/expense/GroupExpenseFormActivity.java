package com.ptuddd.cowallet.group.expense;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.ptuddd.cowallet.R;
import com.ptuddd.cowallet.core.model.GroupExpense;
import com.ptuddd.cowallet.core.model.GroupExpenseSplit;
import com.ptuddd.cowallet.core.model.GroupMember;
import com.ptuddd.cowallet.core.network.ApiClient;
import com.ptuddd.cowallet.core.utils.NavConstants;
import com.ptuddd.cowallet.databinding.ActivityGroupExpenseFormBinding;
import com.ptuddd.cowallet.group.GroupApi;
import com.ptuddd.cowallet.group.list.GroupRepository;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class GroupExpenseFormActivity extends AppCompatActivity {

    private ActivityGroupExpenseFormBinding binding;
    private GroupRepository repository;
    private GroupApi api;
    private SplitMemberAdapter adapter;
    private String groupId;
    private String splitMode = "equal";
    private final List<GroupMember> members = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityGroupExpenseFormBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        groupId = getIntent().getStringExtra(NavConstants.EXTRA_GROUP_ID);
        repository = new GroupRepository(this);
        api = ApiClient.getRetrofit(this).create(GroupApi.class);
        adapter = new SplitMemberAdapter();

        binding.rvSplitMembers.setLayoutManager(new LinearLayoutManager(this));
        binding.rvSplitMembers.setAdapter(adapter);
        binding.btnBack.setOnClickListener(v -> finish());

        binding.toggleSplitMode.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            if (checkedId == R.id.btnSplitEqual) {
                splitMode = "equal";
                binding.tvSplitSummary.setText("Chia đều cho thành viên đã chọn");
            } else if (checkedId == R.id.btnSplitExact) {
                splitMode = "exact";
                binding.tvSplitSummary.setText("Nhập số tiền cụ thể cho từng người");
            } else if (checkedId == R.id.btnSplitPercent) {
                splitMode = "percent";
                binding.tvSplitSummary.setText("Nhập phần trăm (%) — tổng phải bằng 100%");
            }
            adapter.setSplitMode(splitMode);
        });

        binding.btnSaveExpense.setOnClickListener(v -> saveExpense());
        loadMembers();
    }

    private void loadMembers() {
        if (groupId == null) return;
        repository.fetchGroupMembers(groupId, new GroupRepository.RepoCallback<List<GroupMember>>() {
            @Override
            public void onSuccess(List<GroupMember> data) {
                members.clear();
                members.addAll(data);
                adapter.setMembers(members);

                List<String> names = new ArrayList<>();
                for (GroupMember m : members) {
                    String shortId = m.userId != null && m.userId.length() > 8
                            ? m.userId.substring(0, 8) : m.userId;
                    names.add("Thành viên " + shortId);
                }
                ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(
                        GroupExpenseFormActivity.this,
                        android.R.layout.simple_spinner_dropdown_item, names);
                binding.spinnerPaidBy.setAdapter(spinnerAdapter);
            }

            @Override
            public void onError(String message) {
                Toast.makeText(GroupExpenseFormActivity.this, message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void saveExpense() {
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

        List<GroupExpenseSplit> splits = new ArrayList<>();
        if ("equal".equals(splitMode)) {
            long base = totalAmount / selected.size();
            long rem = totalAmount % selected.size();
            for (int i = 0; i < selected.size(); i++) {
                GroupExpenseSplit s = new GroupExpenseSplit();
                s.userId = selected.get(i).userId;
                s.amount = base + (i == 0 ? rem : 0);
                splits.add(s);
            }
        } else if ("exact".equals(splitMode)) {
            long sum = 0;
            for (SplitMemberAdapter.MemberSplitItem item : selected) {
                sum += item.inputValue;
                GroupExpenseSplit s = new GroupExpenseSplit();
                s.userId = item.userId;
                s.amount = item.inputValue;
                splits.add(s);
            }
            if (sum != totalAmount) {
                Toast.makeText(this, "Tổng tiền chia (" + sum + ") chưa khớp hóa đơn (" + totalAmount + ")", Toast.LENGTH_SHORT).show();
                return;
            }
        } else {
            long pctSum = 0;
            for (SplitMemberAdapter.MemberSplitItem item : selected) {
                pctSum += item.inputValue;
                GroupExpenseSplit s = new GroupExpenseSplit();
                s.userId = item.userId;
                s.amount = (totalAmount * item.inputValue) / 100;
                splits.add(s);
            }
            if (pctSum != 100) {
                Toast.makeText(this, "Tổng phần trăm phải bằng 100% (hiện tại: " + pctSum + "%)", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        int payerIdx = Math.max(0, binding.spinnerPaidBy.getSelectedItemPosition());
        String paidBy = members.get(payerIdx).userId;

        GroupExpense expense = new GroupExpense();
        expense.groupId = groupId;
        expense.paidBy = paidBy;
        expense.title = title;
        expense.totalAmount = totalAmount;
        expense.splitType = splitMode;
        expense.note = binding.etNote.getText() != null ? binding.etNote.getText().toString().trim() : "";

        api.createGroupExpense("return=representation", expense).enqueue(new Callback<List<GroupExpense>>() {
            @Override
            public void onResponse(Call<List<GroupExpense>> call, Response<List<GroupExpense>> response) {
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    String expenseId = response.body().get(0).id;
                    for (GroupExpenseSplit s : splits) s.expenseId = expenseId;
                    api.createGroupExpenseSplits("return=minimal", splits).enqueue(new Callback<List<GroupExpenseSplit>>() {
                        @Override
                        public void onResponse(Call<List<GroupExpenseSplit>> c2, Response<List<GroupExpenseSplit>> r2) {
                            Toast.makeText(GroupExpenseFormActivity.this, "Đã lưu khoản chi chung!", Toast.LENGTH_SHORT).show();
                            finish();
                        }

                        @Override
                        public void onFailure(Call<List<GroupExpenseSplit>> c2, Throwable t) {
                            finish();
                        }
                    });
                } else {
                    Toast.makeText(GroupExpenseFormActivity.this, "Lỗi lưu khoản chi (" + response.code() + ")", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<List<GroupExpense>> call, Throwable t) {
                Toast.makeText(GroupExpenseFormActivity.this, "Lỗi kết nối: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}
