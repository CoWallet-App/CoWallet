package com.ptuddd.cowallet.group.list;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.ptuddd.cowallet.core.model.Group;
import com.ptuddd.cowallet.core.session.SessionManager;
import com.ptuddd.cowallet.core.utils.NavConstants;
import com.ptuddd.cowallet.databinding.FragmentGroupListBinding;
import com.ptuddd.cowallet.group.debt.GroupDebtActivity;
import com.ptuddd.cowallet.group.detail.GroupDetailActivity;
import com.ptuddd.cowallet.group.invite_qr.GroupInviteQrActivity;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class GroupListFragment extends Fragment {

    private FragmentGroupListBinding binding;
    private GroupRepository repository;
    private GroupAdapter adapter;
    private final List<Group> currentGroups = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentGroupListBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repository = new GroupRepository(requireContext());
        adapter = new GroupAdapter(group -> {
            Intent intent = new Intent(requireContext(), GroupDetailActivity.class);
            intent.putExtra(NavConstants.EXTRA_GROUP_ID, group.id);
            intent.putExtra("group_name", group.name);
            intent.putExtra("invite_code", group.inviteCode);
            startActivity(intent);
        });

        binding.rvGroups.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvGroups.setAdapter(adapter);

        binding.swipeRefresh.setOnRefreshListener(this::loadGroups);
        binding.btnCreateGroup.setOnClickListener(v -> showCreateGroupDialog());
        binding.btnJoinQr.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), GroupInviteQrActivity.class);
            startActivity(intent);
        });
        binding.btnQuickSettle.setOnClickListener(v -> {
            if (currentGroups.isEmpty()) {
                Toast.makeText(requireContext(), "Chưa có nhóm nào để tối giản nợ", Toast.LENGTH_SHORT).show();
                return;
            }
            Group first = currentGroups.get(0);
            Intent intent = new Intent(requireContext(), GroupDebtActivity.class);
            intent.putExtra(NavConstants.EXTRA_GROUP_ID, first.id);
            startActivity(intent);
        });

        loadGroups();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadGroups();
    }

    private void loadGroups() {
        binding.swipeRefresh.setRefreshing(true);
        repository.fetchGroups(new GroupRepository.RepoCallback<List<Group>>() {
            @Override
            public void onSuccess(List<Group> data) {
                if (!isAdded()) return;
                binding.swipeRefresh.setRefreshing(false);
                currentGroups.clear();
                if (data != null) currentGroups.addAll(data);
                adapter.submitList(currentGroups);
                binding.tvEmptyGroups.setVisibility(currentGroups.isEmpty() ? View.VISIBLE : View.GONE);
                binding.rvGroups.setVisibility(currentGroups.isEmpty() ? View.GONE : View.VISIBLE);
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                binding.swipeRefresh.setRefreshing(false);
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showCreateGroupDialog() {
        EditText input = new EditText(requireContext());
        input.setHint("Tên nhóm (vd: Ở Trọ 2026)");
        new AlertDialog.Builder(requireContext())
                .setTitle("Tạo nhóm quỹ mới")
                .setView(input)
                .setPositiveButton("Tạo", (dialog, which) -> {
                    String name = input.getText().toString().trim();
                    if (TextUtils.isEmpty(name)) {
                        Toast.makeText(requireContext(), "Vui lòng nhập tên nhóm", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String userId = SessionManager.getInstance(requireContext()).getUserId();
                    repository.createGroup(name, generateInviteCode(), userId, new GroupRepository.RepoCallback<Group>() {
                        @Override
                        public void onSuccess(Group data) {
                            if (!isAdded()) return;
                            Toast.makeText(requireContext(), "Đã tạo nhóm " + data.name, Toast.LENGTH_SHORT).show();
                            loadGroups();
                        }

                        @Override
                        public void onError(String message) {
                            if (!isAdded()) return;
                            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private String generateInviteCode() {
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        Random rnd = new Random();
        StringBuilder sb = new StringBuilder(6);
        for (int i = 0; i < 6; i++) {
            sb.append(chars.charAt(rnd.nextInt(chars.length())));
        }
        return sb.toString();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
