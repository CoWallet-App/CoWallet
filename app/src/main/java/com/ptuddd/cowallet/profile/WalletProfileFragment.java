package com.ptuddd.cowallet.profile;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.ptuddd.cowallet.auth.login.LoginActivity;
import com.ptuddd.cowallet.core.session.SessionManager;
import com.ptuddd.cowallet.core.utils.ThemeUtils;
import com.ptuddd.cowallet.databinding.FragmentProfileWalletBinding;

/**
 * Tab Ví tiền, Mục tiêu tiết kiệm & Hồ sơ cài đặt (TV1 phụ trách).
 */
public class WalletProfileFragment extends Fragment {

    private FragmentProfileWalletBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentProfileWalletBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        SessionManager session = SessionManager.getInstance(requireContext());
        binding.switchM1DarkMode.setChecked(session.isDarkMode());
        binding.switchM1DarkMode.setOnCheckedChangeListener(
                (buttonView, isChecked) -> ThemeUtils.toggleDarkMode(requireContext(), isChecked)
        );

        binding.btnM1OpenLogin.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), LoginActivity.class))
        );
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
