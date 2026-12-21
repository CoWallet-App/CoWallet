package com.ptuddd.cowallet.group.detail;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.ptuddd.cowallet.core.model.GroupExpense;
import com.ptuddd.cowallet.core.model.GroupExpenseSplit;
import com.ptuddd.cowallet.core.model.GroupMember;
import com.ptuddd.cowallet.core.model.Settlement;
import com.ptuddd.cowallet.core.model.UserProfile;
import com.ptuddd.cowallet.core.session.SessionManager;
import com.ptuddd.cowallet.core.utils.NavConstants;
import com.ptuddd.cowallet.databinding.FragmentGroupMembersBinding;
import com.ptuddd.cowallet.group.list.GroupRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class GroupMembersFragment extends Fragment {

    private FragmentGroupMembersBinding binding;
    private GroupMemberAdapter adapter;
    private GroupRepository repository;
    private String groupId;

    public static GroupMembersFragment newInstance(String groupId) {
        GroupMembersFragment f = new GroupMembersFragment();
        Bundle args = new Bundle();
        args.putString(NavConstants.EXTRA_GROUP_ID, groupId);
        f.setArguments(args);
        return f;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentGroupMembersBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        groupId = getArguments() != null ? getArguments().getString(NavConstants.EXTRA_GROUP_ID) : null;
        repository = new GroupRepository(requireContext());
        adapter = new GroupMemberAdapter();
        binding.rvMembers.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvMembers.setAdapter(adapter);

        binding.btnLeaveGroup.setOnClickListener(v -> confirmLeaveGroup());
        reload();
    }

    public void reload() {
        if (groupId == null || !isAdded() || binding == null) return;
        repository.fetchGroupMembers(groupId, new GroupRepository.RepoCallback<List<GroupMember>>() {
            @Override
            public void onSuccess(List<GroupMember> data) {
                if (!isAdded() || binding == null) return;
                List<String> ids = new ArrayList<>();
                for (GroupMember m : data) ids.add(m.userId);
                repository.fetchProfilesMap(ids, new GroupRepository.RepoCallback<Map<String, UserProfile>>() {
                    @Override
                    public void onSuccess(Map<String, UserProfile> profiles) {
                        if (!isAdded() || binding == null) return;
                        adapter.submitList(data, profiles);
                    }

                    @Override public void onError(String message) {}
                });
            }

            @Override public void onError(String message) {}
        });
    }

    private void confirmLeaveGroup() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Rời khỏi nhóm")
                .setMessage("Bạn chỉ có thể rời nhóm khi đã thanh toán hết công nợ. Tiếp tục kiểm tra?")
                .setPositiveButton("Rời nhóm", (d, w) -> checkDebtAndLeave())
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void checkDebtAndLeave() {
        String userId = SessionManager.getInstance(requireContext()).getUserId();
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
                                        if (!isAdded()) return;
                                        Map<String, Long> net = GroupRepository.computeNetBalances(members, expenses, splits, settlements);
                                        long myNet = net.getOrDefault(userId, 0L);
                                        if (myNet != 0) {
                                            Toast.makeText(requireContext(),
                                                    "Bạn chưa hết nợ trong nhóm (số dư: " + myNet + " đ). Hãy thanh toán trước khi rời!",
                                                    Toast.LENGTH_LONG).show();
                                            return;
                                        }
                                        performLeave(userId);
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

    private void performLeave(String userId) {
        repository.getApi().leaveGroup("eq." + groupId, "eq." + userId).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (!isAdded()) return;
                if (response.isSuccessful()) {
                    Toast.makeText(requireContext(), "Đã rời khỏi nhóm", Toast.LENGTH_SHORT).show();
                    requireActivity().finish();
                } else {
                    Toast.makeText(requireContext(), "Không thể rời nhóm (" + response.code() + ")", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                if (!isAdded()) return;
                Toast.makeText(requireContext(), "Lỗi kết nối: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
