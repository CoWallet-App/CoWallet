package com.ptuddd.cowallet.profile;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.ptuddd.cowallet.R;
import com.ptuddd.cowallet.auth.change_password.ChangePasswordActivity;
import com.ptuddd.cowallet.auth.login.LoginActivity;
import com.ptuddd.cowallet.auth.login.LoginRepository;
import com.ptuddd.cowallet.core.config.SupabaseConfig;
import com.ptuddd.cowallet.core.model.UserProfile;
import com.ptuddd.cowallet.core.network.ResultCallback;
import com.ptuddd.cowallet.core.session.SessionManager;
import com.ptuddd.cowallet.core.utils.ThemeUtils;
import com.ptuddd.cowallet.databinding.FragmentProfileBinding;
import com.ptuddd.cowallet.profile.edit.EditProfileActivity;

/**
 * Tab Cá nhân & Cài đặt tài khoản (Module 1).
 */
public class ProfileFragment extends Fragment {

    private FragmentProfileBinding binding;
    private SessionManager sessionManager;
    private LoginRepository loginRepository;
    private ProfileRepository profileRepository;
    private String currentBankAccountNo = "";
    private boolean wasLoggedIn = false;

    private final ActivityResultLauncher<Intent> formLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK) {
                    refreshProfile();
                }
            });

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Context context = requireContext();
        sessionManager = SessionManager.getInstance(context);
        loginRepository = new LoginRepository(context);
        profileRepository = new ProfileRepository(context);
        wasLoggedIn = sessionManager.isLoggedIn();

        setupListeners();
        renderSessionState();
        refreshProfile();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (binding == null) {
            return;
        }
        boolean loggedIn = sessionManager.isLoggedIn();
        renderSessionState();
        if (loggedIn && !wasLoggedIn) {
            refreshProfile();
        }
        wasLoggedIn = loggedIn;
    }

    private void setupListeners() {
        binding.swipeRefreshM1Profile.setOnRefreshListener(this::refreshProfile);

        // Gán trạng thái đã lưu trước khi gắn listener để tránh kích hoạt toggle lặp lại khi tạo view
        binding.switchM1DarkMode.setChecked(sessionManager.isDarkMode());
        binding.switchM1DarkMode.setOnCheckedChangeListener(
                (buttonView, isChecked) -> ThemeUtils.toggleDarkMode(requireContext(), isChecked)
        );
        binding.rowM1DarkMode.setOnClickListener(v -> binding.switchM1DarkMode.toggle());

        binding.btnM1OpenLogin.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), LoginActivity.class))
        );

        View.OnClickListener openProfileListener = v -> openEditProfile();
        binding.btnM1EditProfile.setOnClickListener(openProfileListener);
        binding.rowM1EditProfile.setOnClickListener(openProfileListener);
        binding.cardM1BankInfo.setOnClickListener(openProfileListener);

        binding.btnM1CopyBank.setOnClickListener(v -> handleBankAction());

        binding.rowM1ChangePassword.setOnClickListener(v -> {
            if (requireAuthenticated()) {
                startActivity(new Intent(requireContext(), ChangePasswordActivity.class));
            }
        });

        binding.btnM1Logout.setOnClickListener(v -> confirmLogout());
    }

    private void openEditProfile() {
        if (requireAuthenticated()) {
            formLauncher.launch(new Intent(requireContext(), EditProfileActivity.class));
        }
    }

    private void renderSessionState() {
        boolean loggedIn = sessionManager.isLoggedIn();
        binding.btnM1OpenLogin.setVisibility(loggedIn ? View.GONE : View.VISIBLE);
        binding.btnM1EditProfile.setVisibility(loggedIn ? View.VISIBLE : View.GONE);
        binding.btnM1Logout.setVisibility(loggedIn ? View.VISIBLE : View.GONE);
        binding.cardM1BankInfo.setVisibility(loggedIn ? View.VISIBLE : View.GONE);

        if (loggedIn) {
            String name = sessionManager.getUserName();
            String email = sessionManager.getUserEmail();
            binding.tvM1UserName.setText(name != null && !name.isEmpty() ? name : email);
            binding.tvM1UserEmail.setText(email);
            renderPhone(sessionManager.getUserPhone());
            renderAvatar(sessionManager.getUserAvatarUrl());
            renderBankSummary(sessionManager.getBankName(), sessionManager.getBankAccountNo());
        } else {
            currentBankAccountNo = "";
            binding.tvM1UserName.setText(R.string.m1_guest_name);
            binding.tvM1UserEmail.setText(R.string.m1_guest_email);
            binding.tvM1UserPhone.setVisibility(View.GONE);
            binding.imgM1Avatar.setImageResource(R.drawable.ic_profile_person);
        }
    }

    private void refreshProfile() {
        if (binding == null) {
            return;
        }
        if (!sessionManager.isLoggedIn() || !SupabaseConfig.isConfigured()) {
            binding.swipeRefreshM1Profile.setRefreshing(false);
            renderSessionState();
            return;
        }

        binding.swipeRefreshM1Profile.setRefreshing(true);
        profileRepository.getMyProfile(new ResultCallback<UserProfile>() {
            @Override
            public void onSuccess(UserProfile profile) {
                if (isAdded() && binding != null) {
                    bindProfile(profile);
                    binding.swipeRefreshM1Profile.setRefreshing(false);
                }
            }

            @Override
            public void onError(String message) {
                if (isAdded() && binding != null) {
                    binding.swipeRefreshM1Profile.setRefreshing(false);
                    Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void bindProfile(UserProfile profile) {
        String displayName = profile.fullName != null && !profile.fullName.isEmpty()
                ? profile.fullName
                : sessionManager.getUserEmail();
        binding.tvM1UserName.setText(displayName);
        if (profile.email != null && !profile.email.isEmpty()) {
            binding.tvM1UserEmail.setText(profile.email);
        }

        renderPhone(profile.phone);
        renderAvatar(profile.avatarUrl);
        binding.cardM1BankInfo.setVisibility(View.VISIBLE);
        renderBankSummary(profile.bankName, profile.bankAccountNo);
    }

    private void renderPhone(String phone) {
        String cleanPhone = phone != null ? phone.trim() : "";
        if (cleanPhone.isEmpty()) {
            binding.tvM1UserPhone.setVisibility(View.GONE);
        } else {
            binding.tvM1UserPhone.setText(cleanPhone);
            binding.tvM1UserPhone.setVisibility(View.VISIBLE);
        }
    }

    private void renderAvatar(String avatarUrl) {
        if (!isAdded() || binding == null) {
            return;
        }
        if (avatarUrl != null && !avatarUrl.trim().isEmpty()) {
            Glide.with(this)
                    .load(avatarUrl.trim())
                    .circleCrop()
                    .placeholder(R.drawable.img_launcher_piggy)
                    .error(R.drawable.img_launcher_piggy)
                    .into(binding.imgM1Avatar);
        } else {
            Glide.with(this)
                    .load(R.drawable.img_launcher_piggy)
                    .circleCrop()
                    .into(binding.imgM1Avatar);
        }
    }

    private void renderBankSummary(String bankName, String bankAccountNo) {
        String normalizedAccount = ProfileValidator.normalizeBankAccount(bankAccountNo);
        if (!normalizedAccount.isEmpty()) {
            currentBankAccountNo = normalizedAccount;
            binding.tvM1BankSummary.setText(ProfileValidator.formatBankSummary(bankName, normalizedAccount));
            binding.btnM1CopyBank.setText(R.string.m1_btn_copy_stk);
        } else {
            currentBankAccountNo = "";
            binding.tvM1BankSummary.setText(R.string.m1_bank_not_set);
            binding.btnM1CopyBank.setText(R.string.m1_btn_set_stk);
        }
    }

    private void handleBankAction() {
        if (currentBankAccountNo.isEmpty()) {
            openEditProfile();
            return;
        }
        ClipboardManager clipboard = (ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText("bank_account_no", currentBankAccountNo));
            Toast.makeText(requireContext(), R.string.m1_copy_bank_success, Toast.LENGTH_SHORT).show();
        }
    }

    private void confirmLogout() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.m1_logout_confirm_title)
                .setMessage(R.string.m1_logout_confirm_message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.m1_setting_logout, (dialog, which) -> performLogout())
                .show();
    }

    private void performLogout() {
        if (binding != null) {
            binding.btnM1Logout.setEnabled(false);
        }
        loginRepository.signOut(new ResultCallback<Void>() {
            @Override
            public void onSuccess(Void data) {
                navigateToLogin();
            }

            @Override
            public void onError(String message) {
                navigateToLogin();
            }
        });
    }

    private void navigateToLogin() {
        if (!isAdded()) {
            return;
        }
        Intent intent = new Intent(requireContext(), LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }

    private boolean requireAuthenticated() {
        if (!sessionManager.isLoggedIn()) {
            Toast.makeText(requireContext(), R.string.m1_error_not_logged_in, Toast.LENGTH_SHORT).show();
            startActivity(new Intent(requireContext(), LoginActivity.class));
            return false;
        }
        return true;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
