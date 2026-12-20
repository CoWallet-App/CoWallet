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
import com.ptuddd.cowallet.core.model.GroupExpenseSplit;
import com.ptuddd.cowallet.core.model.GroupMember;
import com.ptuddd.cowallet.core.model.Settlement;
import com.ptuddd.cowallet.core.model.UserProfile;
import com.ptuddd.cowallet.core.utils.NavConstants;
import com.ptuddd.cowallet.databinding.FragmentGroupDebtsBinding;
import com.ptuddd.cowallet.group.debt.DebtSimplifier;
import com.ptuddd.cowallet.group.debt.DebtSuggestionAdapter;
import com.ptuddd.cowallet.group.debt.GroupDebtActivity;
import com.ptuddd.cowallet.group.list.GroupRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class GroupDebtsFragment extends Fragment {

    private FragmentGroupDebtsBinding binding;
    private GroupRepository repository;
    private DebtSuggestionAdapter adapter;
    private String groupId;

    public static GroupDebtsFragment newInstance(String groupId) {
        GroupDebtsFragment f = new GroupDebtsFragment();
        Bundle args = new Bundle();
        args.putString(NavConstants.EXTRA_GROUP_ID, groupId);
        f.setArguments(args);
        return f;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentGroupDebtsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        groupId = getArguments() != null ? getArguments().getString(NavConstants.EXTRA_GROUP_ID) : null;
        repository = new GroupRepository(requireContext());
        adapter = new DebtSuggestionAdapter(s -> openSettleUp());
        binding.rvDebts.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvDebts.setAdapter(adapter);
        binding.btnOpenSettleUp.setOnClickListener(v -> openSettleUp());
        reload();
    }

    public void reload() {
        if (groupId == null || !isAdded() || binding == null) return;
        repository.fetchGroupMembers(groupId, new GroupRepository.RepoCallback<List<GroupMember>>() {
            @Override
            public void onSuccess(List<GroupMember> members) {
                repository.fetchGroupExpenses(groupId, new GroupRepository.RepoCallback<List<GroupExpense>>() {
                    @Override
                    public void onSuccess(List<GroupExpense> expenses) {
                        repository.fetchGroupSplits(expenses, new GroupRepository.RepoCallback<List<GroupExpenseSplit>>() {
                            @Override
                            public void onSuccess(List<GroupExpenseSplit> splits) {
                                repository.fetchSettlements(groupId, new GroupRepository.RepoCallback<List<Settlement>>() {
                                    @Override
                                    public void onSuccess(List<Settlement> settlements) {
                                        List<String> ids = new ArrayList<>();
                                        for (GroupMember m : members) ids.add(m.userId);
                                        repository.fetchProfilesMap(ids, new GroupRepository.RepoCallback<Map<String, UserProfile>>() {
                                            @Override
                                            public void onSuccess(Map<String, UserProfile> profiles) {
                                                if (!isAdded() || binding == null) return;
                                                Map<String, Long> net = GroupRepository.computeNetBalances(members, expenses, splits, settlements);
                                                List<DebtSimplifier.TransferSuggestion> list = DebtSimplifier.simplify(net);
                                                adapter.submitList(list, profiles);
                                                binding.tvEmptyDebts.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
                                            }

                                            @Override public void onError(String m) {}
                                        });
                                    }

                                    @Override public void onError(String m) {}
                                });
                            }

                            @Override public void onError(String m) {}
                        });
                    }

                    @Override public void onError(String m) {}
                });
            }

            @Override public void onError(String m) {}
        });
    }

    private void openSettleUp() {
        Intent intent = new Intent(requireContext(), GroupDebtActivity.class);
        intent.putExtra(NavConstants.EXTRA_GROUP_ID, groupId);
        startActivity(intent);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
