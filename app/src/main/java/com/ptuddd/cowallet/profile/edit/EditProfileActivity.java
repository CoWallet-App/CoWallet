package com.ptuddd.cowallet.profile.edit;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.ptuddd.cowallet.R;
import com.ptuddd.cowallet.auth.AuthValidator;
import com.ptuddd.cowallet.core.config.SupabaseConfig;
import com.ptuddd.cowallet.core.model.UserProfile;
import com.ptuddd.cowallet.core.network.ResultCallback;
import com.ptuddd.cowallet.core.session.SessionManager;
import com.ptuddd.cowallet.databinding.ActivityProfileEditBinding;
import com.ptuddd.cowallet.profile.ProfileRepository;
import com.ptuddd.cowallet.profile.ProfileValidator;

public class EditProfileActivity extends AppCompatActivity {

    private static final String[] POPULAR_BANKS = {
            "MB Bank (Ngân hàng Quân Đội)",
            "Vietcombank",
            "Techcombank",
            "BIDV",
            "VietinBank",
            "ACB",
            "VPBank",
            "TPBank",
            "Agribank",
            "Sacombank",
            "VIB",
            "MoMo",
            "ZaloPay"
    };

    private ActivityProfileEditBinding binding;
    private ProfileRepository repository;
    private String currentAvatarUrl = "";
    private Uri pendingAvatarUri;

    private final ActivityResultLauncher<String> pickImageLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri == null || isFinishing() || isDestroyed()) {
                    return;
                }
                pendingAvatarUri = uri;
                Glide.with(this)
                        .load(uri)
                        .circleCrop()
                        .placeholder(R.drawable.img_launcher_piggy)
                        .into(binding.imgEditAvatar);
                binding.tvRemoveAvatar.setVisibility(View.VISIBLE);
                Toast.makeText(this, R.string.m1_avatar_pending_hint, Toast.LENGTH_SHORT).show();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityProfileEditBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = new ProfileRepository(this);
        setupBankDropdown();
        setupListeners();
        bindCachedSession(SessionManager.getInstance(this));

        SessionManager session = SessionManager.getInstance(this);
        if (SupabaseConfig.isConfigured() && session.isLoggedIn()) {
            loadProfile();
        }
    }

    private void bindCachedSession(SessionManager session) {
        binding.edtProfileEmail.setText(session.getUserEmail());
        binding.edtProfileName.setText(session.getUserName());
        binding.edtProfilePhone.setText(session.getUserPhone());
        binding.actvBankName.setText(session.getBankName(), false);
        binding.edtBankAccount.setText(session.getBankAccountNo());
        currentAvatarUrl = session.getUserAvatarUrl();
        renderAvatar(currentAvatarUrl);
    }

    private void setupBankDropdown() {
        ArrayAdapter<String> bankAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_list_item_1,
                POPULAR_BANKS
        );
        binding.actvBankName.setAdapter(bankAdapter);
    }

    private void setupListeners() {
        binding.btnProfileBack.setOnClickListener(v -> finish());
        binding.tvProfileTopSave.setOnClickListener(v -> handleSave());
        binding.btnProfileSave.setOnClickListener(v -> handleSave());

        binding.flAvatarContainer.setOnClickListener(v -> pickImageLauncher.launch("image/*"));
        binding.tvChangeAvatar.setOnClickListener(v -> pickImageLauncher.launch("image/*"));
        binding.tvRemoveAvatar.setOnClickListener(v -> clearAvatarSelection());

        binding.tilBankAccount.setEndIconOnClickListener(v -> copyBankAccount());
    }

    private void clearAvatarSelection() {
        pendingAvatarUri = null;
        currentAvatarUrl = "";
        renderAvatar("");
    }

    private void renderAvatar(String avatarUrl) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        boolean hasUrl = avatarUrl != null && !avatarUrl.trim().isEmpty();
        if (hasUrl) {
            Glide.with(this)
                    .load(avatarUrl.trim())
                    .circleCrop()
                    .placeholder(R.drawable.img_launcher_piggy)
                    .error(R.drawable.img_launcher_piggy)
                    .into(binding.imgEditAvatar);
        } else {
            Glide.with(this)
                    .load(R.drawable.img_launcher_piggy)
                    .circleCrop()
                    .into(binding.imgEditAvatar);
        }
        binding.tvRemoveAvatar.setVisibility((hasUrl || pendingAvatarUri != null) ? View.VISIBLE : View.GONE);
    }

    private void loadProfile() {
        setLoading(true);
        repository.getMyProfile(new ResultCallback<UserProfile>() {
            @Override
            public void onSuccess(UserProfile profile) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);
                bindProfile(profile);
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);
                Toast.makeText(EditProfileActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void bindProfile(UserProfile profile) {
        if (profile.email != null && !profile.email.isEmpty()) {
            binding.edtProfileEmail.setText(profile.email);
        }
        if (profile.fullName != null) {
            binding.edtProfileName.setText(profile.fullName);
        }
        if (profile.phone != null) {
            binding.edtProfilePhone.setText(profile.phone);
        }
        if (profile.bankName != null) {
            binding.actvBankName.setText(profile.bankName, false);
        }
        if (profile.bankAccountNo != null) {
            binding.edtBankAccount.setText(profile.bankAccountNo);
        }
        currentAvatarUrl = profile.avatarUrl != null ? profile.avatarUrl.trim() : "";
        if (pendingAvatarUri == null) {
            renderAvatar(currentAvatarUrl);
        }
    }

    private void copyBankAccount() {
        String rawAccount = binding.edtBankAccount.getText() != null
                ? binding.edtBankAccount.getText().toString() : "";
        String accountNo = ProfileValidator.normalizeBankAccount(rawAccount);
        if (accountNo.isEmpty()) {
            Toast.makeText(this, R.string.m1_bank_not_set, Toast.LENGTH_SHORT).show();
            return;
        }
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText("bank_account_no", accountNo));
            Toast.makeText(this, R.string.m1_copy_bank_success, Toast.LENGTH_SHORT).show();
        }
    }

    private void handleSave() {
        binding.tilProfileName.setError(null);
        binding.tilProfilePhone.setError(null);
        binding.tilBankName.setError(null);
        binding.tilBankAccount.setError(null);

        String fullName = binding.edtProfileName.getText() != null
                ? binding.edtProfileName.getText().toString().trim() : "";
        String rawPhone = binding.edtProfilePhone.getText() != null
                ? binding.edtProfilePhone.getText().toString().trim() : "";
        String bankName = binding.actvBankName.getText() != null
                ? binding.actvBankName.getText().toString().trim() : "";
        String rawBankAccountNo = binding.edtBankAccount.getText() != null
                ? binding.edtBankAccount.getText().toString().trim() : "";

        if (!AuthValidator.isNonBlank(fullName)) {
            binding.tilProfileName.setError("Vui lòng nhập họ và tên");
            return;
        }
        if (!ProfileValidator.isValidPhone(rawPhone)) {
            binding.tilProfilePhone.setError(getString(R.string.m1_error_invalid_phone));
            return;
        }

        String phone = ProfileValidator.normalizePhone(rawPhone);
        String bankAccountNo = ProfileValidator.normalizeBankAccount(rawBankAccountNo);

        if (!bankAccountNo.isEmpty() && bankName.isEmpty()) {
            binding.tilBankName.setError(getString(R.string.m1_error_bank_name_required));
            return;
        }
        if (!bankName.isEmpty() && bankAccountNo.isEmpty()) {
            binding.tilBankAccount.setError(getString(R.string.m1_error_bank_account_required));
            return;
        }
        if (!ProfileValidator.isValidBankAccount(bankAccountNo)) {
            binding.tilBankAccount.setError(getString(R.string.m1_error_invalid_bank_account));
            return;
        }
        if (!SupabaseConfig.isConfigured()) {
            Toast.makeText(this, R.string.m1_error_supabase_config, Toast.LENGTH_LONG).show();
            return;
        }

        setLoading(true);
        if (pendingAvatarUri != null) {
            repository.uploadAvatar(pendingAvatarUri, new ResultCallback<String>() {
                @Override
                public void onSuccess(String uploadedUrl) {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    currentAvatarUrl = uploadedUrl;
                    pendingAvatarUri = null;
                    saveProfileFields(fullName, phone, bankName, bankAccountNo, uploadedUrl);
                }

                @Override
                public void onError(String message) {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    setLoading(false);
                    Toast.makeText(EditProfileActivity.this, message, Toast.LENGTH_LONG).show();
                }
            });
        } else {
            saveProfileFields(fullName, phone, bankName, bankAccountNo, currentAvatarUrl);
        }
    }

    private void saveProfileFields(
            String fullName,
            String phone,
            String bankName,
            String bankAccountNo,
            String avatarUrl
    ) {
        repository.updateMyProfile(
                fullName,
                phone,
                bankName,
                bankAccountNo,
                avatarUrl,
                new ResultCallback<UserProfile>() {
                    @Override
                    public void onSuccess(UserProfile data) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        setLoading(false);
                        Toast.makeText(EditProfileActivity.this, R.string.m1_profile_saved, Toast.LENGTH_SHORT).show();
                        setResult(RESULT_OK);
                        finish();
                    }

                    @Override
                    public void onError(String message) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        setLoading(false);
                        Toast.makeText(EditProfileActivity.this, message, Toast.LENGTH_LONG).show();
                    }
                }
        );
    }

    private void setLoading(boolean loading) {
        binding.btnProfileSave.setEnabled(!loading);
        binding.tvProfileTopSave.setEnabled(!loading);
        binding.flAvatarContainer.setEnabled(!loading);
        binding.tvChangeAvatar.setEnabled(!loading);
        binding.tvRemoveAvatar.setEnabled(!loading);
        binding.progressProfileEdit.setVisibility(loading ? View.VISIBLE : View.GONE);
    }
}
