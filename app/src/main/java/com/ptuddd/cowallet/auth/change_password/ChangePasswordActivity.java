package com.ptuddd.cowallet.auth.change_password;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.ptuddd.cowallet.R;
import com.ptuddd.cowallet.auth.AuthValidator;
import com.ptuddd.cowallet.core.config.SupabaseConfig;
import com.ptuddd.cowallet.core.network.ResultCallback;
import com.ptuddd.cowallet.core.session.SessionManager;
import com.ptuddd.cowallet.databinding.ActivityAuthChangePasswordBinding;

public class ChangePasswordActivity extends AppCompatActivity {

    private ActivityAuthChangePasswordBinding binding;
    private ChangePasswordRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAuthChangePasswordBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = new ChangePasswordRepository(this);
        binding.btnM1Back.setOnClickListener(v -> finish());
        binding.tvM1TopSavePassword.setOnClickListener(v -> handleChangePassword());
        binding.btnM1UpdatePassword.setOnClickListener(v -> handleChangePassword());
    }

    private void handleChangePassword() {
        binding.tilM1CurrentPassword.setError(null);
        binding.tilM1NewPassword.setError(null);
        binding.tilM1ConfirmPassword.setError(null);

        String currentPassword = binding.edtM1CurrentPassword.getText() != null
                ? binding.edtM1CurrentPassword.getText().toString() : "";
        String newPassword = binding.edtM1NewPassword.getText() != null
                ? binding.edtM1NewPassword.getText().toString() : "";
        String confirmPassword = binding.edtM1ConfirmPassword.getText() != null
                ? binding.edtM1ConfirmPassword.getText().toString() : "";

        if (currentPassword.isEmpty()) {
            binding.tilM1CurrentPassword.setError(getString(R.string.m1_error_current_password_required));
            return;
        }
        if (!AuthValidator.isValidPassword(newPassword) || !hasLetterAndDigit(newPassword)) {
            binding.tilM1NewPassword.setError(getString(R.string.m1_error_password_alphanumeric));
            return;
        }
        if (currentPassword.equals(newPassword)) {
            binding.tilM1NewPassword.setError(getString(R.string.m1_error_new_password_same));
            return;
        }
        if (!AuthValidator.passwordsMatch(newPassword, confirmPassword)) {
            binding.tilM1ConfirmPassword.setError("Mật khẩu xác nhận không khớp");
            return;
        }
        if (!SupabaseConfig.isConfigured()) {
            Toast.makeText(this, R.string.m1_error_supabase_config, Toast.LENGTH_LONG).show();
            return;
        }

        SessionManager session = SessionManager.getInstance(this);
        if (!session.isLoggedIn()) {
            Toast.makeText(this, R.string.m1_error_not_logged_in, Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);
        repository.verifyAndUpdatePassword(
                session.getUserEmail(),
                currentPassword,
                newPassword,
                new ResultCallback<Void>() {
                    @Override
                    public void onSuccess(Void data) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        setLoading(false);
                        Toast.makeText(ChangePasswordActivity.this, R.string.m1_password_updated, Toast.LENGTH_SHORT).show();
                        finish();
                    }

                    @Override
                    public void onError(String message) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        setLoading(false);
                        if (message != null && message.contains("hiện tại")) {
                            binding.tilM1CurrentPassword.setError(message);
                        } else {
                            Toast.makeText(ChangePasswordActivity.this, message, Toast.LENGTH_LONG).show();
                        }
                    }
                }
        );
    }

    private boolean hasLetterAndDigit(String value) {
        boolean hasLetter = false;
        boolean hasDigit = false;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (Character.isLetter(c)) {
                hasLetter = true;
            } else if (Character.isDigit(c)) {
                hasDigit = true;
            }
        }
        return hasLetter && hasDigit;
    }

    private void setLoading(boolean loading) {
        binding.btnM1UpdatePassword.setEnabled(!loading);
        binding.tvM1TopSavePassword.setEnabled(!loading);
        binding.progressM1ChangePassword.setVisibility(loading ? View.VISIBLE : View.GONE);
    }
}
