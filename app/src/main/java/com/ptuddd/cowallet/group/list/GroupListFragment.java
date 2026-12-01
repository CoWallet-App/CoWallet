package com.ptuddd.cowallet.group.list;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.ptuddd.cowallet.core.network.SupabaseRealtimeClient;
import com.ptuddd.cowallet.databinding.FragmentGroupListBinding;

/**
 * Tab Danh sách Nhóm (group/list/ — TV3 phụ trách).
 */
public class GroupListFragment extends Fragment {

    private FragmentGroupListBinding binding;
    private SupabaseRealtimeClient realtimeClient;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentGroupListBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        realtimeClient = new SupabaseRealtimeClient(requireContext());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (realtimeClient != null) {
            realtimeClient.disconnect();
        }
        binding = null;
    }
}
