package com.ptuddd.cowallet.analytics.personal_chart;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.ptuddd.cowallet.databinding.FragmentAnalyticsPersonalBinding;

/**
 * Tab Báo cáo, Ngân sách tháng & Tiện ích (analytics/personal_chart/ — TV4 phụ trách).
 */
public class AnalyticsFragment extends Fragment {

    private FragmentAnalyticsPersonalBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentAnalyticsPersonalBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
