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

import com.ptuddd.cowallet.core.utils.NavConstants;
import com.ptuddd.cowallet.databinding.FragmentGroupDebtsBinding;
import com.ptuddd.cowallet.group.debt.DebtSuggestionAdapter;
import com.ptuddd.cowallet.group.debt.GroupDebtActivity;

public class GroupDebtsFragment extends Fragment {

    private FragmentGroupDebtsBinding binding;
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
        binding.rvDebts.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvDebts.setAdapter(new DebtSuggestionAdapter(s -> openSettleUp()));
        binding.btnOpenSettleUp.setOnClickListener(v -> openSettleUp());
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
