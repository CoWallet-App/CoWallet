package com.ptuddd.cowallet.group.list;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.ptuddd.cowallet.R;
import com.ptuddd.cowallet.core.model.Group;
import com.ptuddd.cowallet.core.model.GroupExpense;
import com.ptuddd.cowallet.core.model.GroupExpenseSplit;
import com.ptuddd.cowallet.core.model.GroupMember;
import com.ptuddd.cowallet.core.model.Settlement;
import com.ptuddd.cowallet.core.session.SessionManager;
import com.ptuddd.cowallet.core.utils.NavConstants;
import com.ptuddd.cowallet.databinding.DialogGroupCreateBinding;
import com.ptuddd.cowallet.databinding.FragmentGroupListBinding;
import com.ptuddd.cowallet.group.debt.GroupDebtActivity;
import com.ptuddd.cowallet.group.detail.GroupDetailActivity;
import com.ptuddd.cowallet.group.invite_qr.GroupInviteQrActivity;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class GroupListFragment extends Fragment {

    private FragmentGroupListBinding binding;
    private GroupRepository repository;
    private GroupAdapter adapter;
    private final List<Group> currentGroups = new ArrayList<>();
    private final NumberFormat vndFormat = NumberFormat.getInstance(new Locale("vi", "VN"));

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
            intent.putExtra("join_only", true);
            startActivity(intent);
        });
        binding.btnQuickSettle.setOnClickListener(v -> openSettlePicker());

        loadGroups();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadGroups();
    }

    private void loadGroups() {
        if (binding == null) return;
        binding.swipeRefresh.setRefreshing(true);
        repository.fetchGroups(new GroupRepository.RepoCallback<List<Group>>() {
            @Override
            public void onSuccess(List<Group> data) {
                if (!isAdded() || binding == null) return;
                binding.swipeRefresh.setRefreshing(false);
                currentGroups.clear();
                if (data != null) currentGroups.addAll(data);
                adapter.submitList(currentGroups);
                binding.tvEmptyGroups.setVisibility(currentGroups.isEmpty() ? View.VISIBLE : View.GONE);
                binding.rvGroups.setVisibility(currentGroups.isEmpty() ? View.GONE : View.VISIBLE);
                calculateTotalNetBalance();
            }

            @Override
            public void onError(String message) {
                if (!isAdded() || binding == null) return;
                binding.swipeRefresh.setRefreshing(false);
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void calculateTotalNetBalance() {
        if (currentGroups.isEmpty() || !isAdded() || binding == null) {
            if (binding != null) {
                binding.tvNetGroupBalance.setText("+0 đ");
                binding.tvNetBreakdown.setText("Bạn nhận: 0 đ  •  Bạn nợ: 0 đ");
            }
            return;
        }
        String myId = SessionManager.getInstance(requireContext()).getUserId();
        AtomicLong totalReceive = new AtomicLong(0);
        AtomicLong totalOwe = new AtomicLong(0);
        AtomicInteger remaining = new AtomicInteger(currentGroups.size());

        for (Group g : currentGroups) {
            repository.fetchGroupMembers(g.id, new GroupRepository.RepoCallback<List<GroupMember>>() {
                @Override
                public void onSuccess(List<GroupMember> members) {
                    repository.fetchGroupExpenses(g.id, new GroupRepository.RepoCallback<List<GroupExpense>>() {
                        @Override
                        public void onSuccess(List<GroupExpense> expenses) {
                            repository.fetchGroupSplits(expenses, new GroupRepository.RepoCallback<List<GroupExpenseSplit>>() {
                                @Override
                                public void onSuccess(List<GroupExpenseSplit> splits) {
                                    repository.fetchSettlements(g.id, new GroupRepository.RepoCallback<List<Settlement>>() {
                                        @Override
                                        public void onSuccess(List<Settlement> settlements) {
                                            Map<String, Long> net = GroupRepository.computeNetBalances(members, expenses, splits, settlements);
                                            long myNet = net.getOrDefault(myId, 0L);
                                            if (isAdded() && adapter != null) {
                                                adapter.updateGroupStats(g.id, members.size(), myNet);
                                            }
                                            if (myNet > 0) totalReceive.addAndGet(myNet);
                                            else if (myNet < 0) totalOwe.addAndGet(-myNet);
                                            if (remaining.decrementAndGet() == 0) updateBanner(totalReceive.get(), totalOwe.get());
                                        }

                                        @Override public void onError(String m) { if (remaining.decrementAndGet() == 0) updateBanner(totalReceive.get(), totalOwe.get()); }
                                    });
                                }

                                @Override public void onError(String m) { if (remaining.decrementAndGet() == 0) updateBanner(totalReceive.get(), totalOwe.get()); }
                            });
                        }

                        @Override public void onError(String m) { if (remaining.decrementAndGet() == 0) updateBanner(totalReceive.get(), totalOwe.get()); }
                    });
                }

                @Override public void onError(String m) { if (remaining.decrementAndGet() == 0) updateBanner(totalReceive.get(), totalOwe.get()); }
            });
        }
    }

    private void updateBanner(long receive, long owe) {
        if (!isAdded() || binding == null) return;
        long net = receive - owe;
        String prefix = net >= 0 ? "+" : "-";
        binding.tvNetGroupBalance.setText(prefix + vndFormat.format(Math.abs(net)) + " đ");
        binding.tvNetBreakdown.setText("Bạn nhận: " + vndFormat.format(receive) + " đ  •  Bạn nợ: " + vndFormat.format(owe) + " đ");
    }

    private void openSettlePicker() {
        if (currentGroups.isEmpty()) {
            Toast.makeText(requireContext(), "Chưa có nhóm nào để tối giản nợ", Toast.LENGTH_SHORT).show();
            return;
        }
        if (currentGroups.size() == 1) {
            Intent intent = new Intent(requireContext(), GroupDebtActivity.class);
            intent.putExtra(NavConstants.EXTRA_GROUP_ID, currentGroups.get(0).id);
            startActivity(intent);
            return;
        }
        String[] names = new String[currentGroups.size()];
        for (int i = 0; i < currentGroups.size(); i++) names[i] = currentGroups.get(i).name;
        new AlertDialog.Builder(requireContext())
                .setTitle("Chọn nhóm để tối giản nợ")
                .setItems(names, (d, which) -> {
                    Intent intent = new Intent(requireContext(), GroupDebtActivity.class);
                    intent.putExtra(NavConstants.EXTRA_GROUP_ID, currentGroups.get(which).id);
                    startActivity(intent);
                })
                .show();
    }

    private void showCreateGroupDialog() {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        DialogGroupCreateBinding sheet = DialogGroupCreateBinding.inflate(getLayoutInflater());

        sheet.btnCloseCreateGroup.setOnClickListener(v -> dialog.dismiss());
        sheet.btnCancelCreateGroup.setOnClickListener(v -> dialog.dismiss());

        sheet.btnConfirmCreateGroup.setOnClickListener(v -> {
            sheet.tilCreateGroupName.setError(null);
            String name = sheet.etCreateGroupName.getText() != null
                    ? sheet.etCreateGroupName.getText().toString().trim() : "";
            String desc = sheet.etCreateGroupDesc.getText() != null
                    ? sheet.etCreateGroupDesc.getText().toString().trim() : "";

            if (TextUtils.isEmpty(name)) {
                sheet.tilCreateGroupName.setError(getString(R.string.m3_create_group_name_required));
                sheet.etCreateGroupName.requestFocus();
                return;
            }

            String userId = SessionManager.getInstance(requireContext()).getUserId();
            if (TextUtils.isEmpty(userId)) {
                Toast.makeText(requireContext(), "Vui lòng đăng nhập lại", Toast.LENGTH_SHORT).show();
                return;
            }

            sheet.btnConfirmCreateGroup.setEnabled(false);
            sheet.btnCancelCreateGroup.setEnabled(false);
            sheet.progressCreateGroup.setVisibility(View.VISIBLE);

            repository.createGroup(name, desc, generateInviteCode(), userId, new GroupRepository.RepoCallback<Group>() {
                @Override
                public void onSuccess(Group data) {
                    if (!isAdded()) return;
                    dialog.dismiss();
                    Toast.makeText(requireContext(), "Đã tạo nhóm " + data.name, Toast.LENGTH_SHORT).show();
                    loadGroups();
                }

                @Override
                public void onError(String message) {
                    if (!isAdded()) return;
                    sheet.btnConfirmCreateGroup.setEnabled(true);
                    sheet.btnCancelCreateGroup.setEnabled(true);
                    sheet.progressCreateGroup.setVisibility(View.GONE);
                    Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                }
            });
        });

        dialog.setContentView(sheet.getRoot());
        dialog.setOnShowListener(d -> {
            FrameLayout bottomSheet = dialog.findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (bottomSheet != null) {
                bottomSheet.setBackgroundColor(Color.TRANSPARENT);
                BottomSheetBehavior<FrameLayout> behavior = BottomSheetBehavior.from(bottomSheet);
                behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
                behavior.setSkipCollapsed(true);
            }
        });
        dialog.show();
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
