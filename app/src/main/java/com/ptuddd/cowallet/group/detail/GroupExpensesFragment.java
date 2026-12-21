package com.ptuddd.cowallet.group.detail;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.ptuddd.cowallet.core.model.GroupExpense;
import com.ptuddd.cowallet.core.model.UserProfile;
import com.ptuddd.cowallet.core.utils.NavConstants;
import com.ptuddd.cowallet.databinding.FragmentGroupExpensesBinding;
import com.ptuddd.cowallet.group.expense.GroupExpenseFormActivity;
import com.ptuddd.cowallet.group.list.GroupRepository;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class GroupExpensesFragment extends Fragment {

    private FragmentGroupExpensesBinding binding;
    private GroupExpenseAdapter adapter;
    private GroupRepository repository;
    private String groupId;

    public static GroupExpensesFragment newInstance(String groupId) {
        GroupExpensesFragment f = new GroupExpensesFragment();
        Bundle args = new Bundle();
        args.putString(NavConstants.EXTRA_GROUP_ID, groupId);
        f.setArguments(args);
        return f;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentGroupExpensesBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        groupId = getArguments() != null ? getArguments().getString(NavConstants.EXTRA_GROUP_ID) : null;
        repository = new GroupRepository(requireContext());
        adapter = new GroupExpenseAdapter(expense -> {
            Intent intent = new Intent(requireContext(), GroupExpenseFormActivity.class);
            intent.putExtra(NavConstants.EXTRA_GROUP_ID, groupId);
            intent.putExtra("expense_id", expense.id);
            intent.putExtra("expense_title", expense.title);
            intent.putExtra("expense_amount", expense.totalAmount);
            intent.putExtra("expense_paid_by", expense.paidBy);
            intent.putExtra("expense_split_type", expense.splitType);
            intent.putExtra("expense_note", expense.note);
            intent.putExtra("expense_date", expense.expenseDate);
            startActivity(intent);
        });
        binding.rvExpenses.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvExpenses.setAdapter(adapter);
        reload();
    }

    public void reload() {
        if (groupId == null || !isAdded() || binding == null) return;
        repository.fetchGroupExpenses(groupId, new GroupRepository.RepoCallback<List<GroupExpense>>() {
            @Override
            public void onSuccess(List<GroupExpense> data) {
                if (!isAdded() || binding == null) return;
                List<String> ids = new ArrayList<>();
                long total = 0;
                for (GroupExpense e : data) {
                    total += e.totalAmount;
                    ids.add(e.paidBy);
                }
                long finalTotal = total;
                repository.fetchProfilesMap(ids, new GroupRepository.RepoCallback<Map<String, UserProfile>>() {
                    @Override
                    public void onSuccess(Map<String, UserProfile> profiles) {
                        if (!isAdded() || binding == null) return;
                        adapter.submitList(data, profiles);
                        NumberFormat nf = NumberFormat.getInstance(new Locale("vi", "VN"));
                        binding.tvExpenseSummary.setText("Tổng chi nhóm: " + nf.format(finalTotal) + " đ");
                        binding.tvEmptyExpenses.setVisibility(data.isEmpty() ? View.VISIBLE : View.GONE);
                    }

                    @Override
                    public void onError(String message) {
                    }
                });
            }

            @Override
            public void onError(String message) {
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
