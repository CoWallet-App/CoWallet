package com.ptuddd.cowallet.group.detail;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.ptuddd.cowallet.core.model.GroupExpense;
import com.ptuddd.cowallet.core.utils.NavConstants;
import com.ptuddd.cowallet.databinding.FragmentGroupExpensesBinding;
import com.ptuddd.cowallet.group.list.GroupRepository;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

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
        adapter = new GroupExpenseAdapter();
        binding.rvExpenses.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvExpenses.setAdapter(adapter);
        reload();
    }

    public void reload() {
        if (groupId == null || !isAdded()) return;
        repository.fetchGroupExpenses(groupId, new GroupRepository.RepoCallback<List<GroupExpense>>() {
            @Override
            public void onSuccess(List<GroupExpense> data) {
                if (!isAdded()) return;
                adapter.submitList(data);
                long total = 0;
                for (GroupExpense e : data) total += e.totalAmount;
                NumberFormat nf = NumberFormat.getInstance(new Locale("vi", "VN"));
                binding.tvExpenseSummary.setText("Tổng chi nhóm: " + nf.format(total) + " đ");
                binding.tvEmptyExpenses.setVisibility(data.isEmpty() ? View.VISIBLE : View.GONE);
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
