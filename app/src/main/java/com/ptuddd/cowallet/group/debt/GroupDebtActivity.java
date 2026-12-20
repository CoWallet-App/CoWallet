package com.ptuddd.cowallet.group.debt;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.ptuddd.cowallet.core.model.GroupExpense;
import com.ptuddd.cowallet.core.model.GroupMember;
import com.ptuddd.cowallet.core.model.Settlement;
import com.ptuddd.cowallet.core.utils.NavConstants;
import com.ptuddd.cowallet.databinding.ActivityGroupDebtBinding;
import com.ptuddd.cowallet.group.list.GroupRepository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GroupDebtActivity extends AppCompatActivity {

    private ActivityGroupDebtBinding binding;
    private GroupRepository repository;
    private DebtSuggestionAdapter adapter;
    private String groupId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityGroupDebtBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        groupId = getIntent().getStringExtra(NavConstants.EXTRA_GROUP_ID);
        repository = new GroupRepository(this);
        adapter = new DebtSuggestionAdapter(this::confirmSettle);

        binding.rvDebtSuggestions.setLayoutManager(new LinearLayoutManager(this));
        binding.rvDebtSuggestions.setAdapter(adapter);
        binding.btnBack.setOnClickListener(v -> finish());

        loadAndSimplify();
    }

    private void loadAndSimplify() {
        if (groupId == null) return;
        repository.fetchGroupMembers(groupId, new GroupRepository.RepoCallback<List<GroupMember>>() {
            @Override
            public void onSuccess(List<GroupMember> members) {
                repository.fetchGroupExpenses(groupId, new GroupRepository.RepoCallback<List<GroupExpense>>() {
                    @Override
                    public void onSuccess(List<GroupExpense> expenses) {
                        repository.fetchSettlements(groupId, new GroupRepository.RepoCallback<List<Settlement>>() {
                            @Override
                            public void onSuccess(List<Settlement> settlements) {
                                computeSuggestions(members, expenses, settlements);
                            }

                            @Override
                            public void onError(String message) {
                                Toast.makeText(GroupDebtActivity.this, message, Toast.LENGTH_SHORT).show();
                            }
                        });
                    }

                    @Override
                    public void onError(String message) {
                        Toast.makeText(GroupDebtActivity.this, message, Toast.LENGTH_SHORT).show();
                    }
                });
            }

            @Override
            public void onError(String message) {
                Toast.makeText(GroupDebtActivity.this, message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void computeSuggestions(List<GroupMember> members, List<GroupExpense> expenses, List<Settlement> settlements) {
        Map<String, Long> net = new HashMap<>();
        for (GroupMember m : members) {
            net.put(m.userId, 0L);
        }
        int memberCount = Math.max(1, members.size());
        for (GroupExpense e : expenses) {
            net.put(e.paidBy, net.getOrDefault(e.paidBy, 0L) + e.totalAmount);
            long perPerson = e.totalAmount / memberCount;
            for (GroupMember m : members) {
                net.put(m.userId, net.getOrDefault(m.userId, 0L) - perPerson);
            }
        }
        for (Settlement s : settlements) {
            net.put(s.fromUserId, net.getOrDefault(s.fromUserId, 0L) + s.amount);
            net.put(s.toUserId, net.getOrDefault(s.toUserId, 0L) - s.amount);
        }

        List<DebtSimplifier.TransferSuggestion> suggestions = DebtSimplifier.simplify(net);
        adapter.submitList(suggestions);
        binding.tvTransferCount.setText(suggestions.size() + " giao dịch tối ưu");
        binding.tvAllSettled.setVisibility(suggestions.isEmpty() ? View.VISIBLE : View.GONE);
        binding.rvDebtSuggestions.setVisibility(suggestions.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void confirmSettle(DebtSimplifier.TransferSuggestion s) {
        new AlertDialog.Builder(this)
                .setTitle("Xác nhận gạch nợ")
                .setMessage("Xác nhận đã thanh toán " + s.amount + " đ?")
                .setPositiveButton("Gạch nợ", (d, w) ->
                        repository.settleDebt(groupId, s.fromUserId, s.toUserId, s.amount, "Settle Up",
                                new GroupRepository.RepoCallback<Void>() {
                                    @Override
                                    public void onSuccess(Void data) {
                                        Toast.makeText(GroupDebtActivity.this, "Đã gạch nợ thành công!", Toast.LENGTH_SHORT).show();
                                        loadAndSimplify();
                                    }

                                    @Override
                                    public void onError(String message) {
                                        Toast.makeText(GroupDebtActivity.this, message, Toast.LENGTH_SHORT).show();
                                    }
                                }))
                .setNegativeButton("Hủy", null)
                .show();
    }
}
