package com.ptuddd.cowallet.group.detail;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.ptuddd.cowallet.core.model.GroupMember;
import com.ptuddd.cowallet.core.network.ApiClient;
import com.ptuddd.cowallet.core.session.SessionManager;
import com.ptuddd.cowallet.core.utils.NavConstants;
import com.ptuddd.cowallet.databinding.FragmentGroupMembersBinding;
import com.ptuddd.cowallet.group.GroupApi;
import com.ptuddd.cowallet.group.list.GroupRepository;

import java.util.List;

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

        binding.btnLeaveGroup.setOnClickListener(v -> leaveGroup());
        reload();
    }

    public void reload() {
        if (groupId == null || !isAdded()) return;
        repository.fetchGroupMembers(groupId, new GroupRepository.RepoCallback<List<GroupMember>>() {
            @Override
            public void onSuccess(List<GroupMember> data) {
                if (!isAdded()) return;
                adapter.submitList(data);
            }

            @Override
            public void onError(String message) {
            }
        });
    }

    private void leaveGroup() {
        String userId = SessionManager.getInstance(requireContext()).getUserId();
        GroupApi api = ApiClient.getRetrofit(requireContext()).create(GroupApi.class);
        api.leaveGroup("eq." + groupId, "eq." + userId).enqueue(new Callback<Void>() {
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
