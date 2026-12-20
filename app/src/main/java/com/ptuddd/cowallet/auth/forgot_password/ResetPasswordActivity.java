package com.ptuddd.cowallet.auth.forgot_password;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.ptuddd.cowallet.R;
import com.ptuddd.cowallet.auth.AuthValidator;
import com.ptuddd.cowallet.auth.login.LoginActivity;
import com.ptuddd.cowallet.core.config.SupabaseConfig;
import com.ptuddd.cowallet.core.network.ResultCallback;
import com.ptuddd.cowallet.databinding.ActivityAuthResetPasswordBinding;

public class ResetPasswordActivity extends AppCompatActivity {

    public static final String EXTRA_EMAIL = "extra_email";
    public static final String EXTRA_RECOVERY_ACCESS_TOKEN = "extra_recovery_access_token";

    private ActivityAuthResetPasswordBinding binding;
    private ForgotPasswordRepository repository;
    private String email = "";
    private String recoveryAccessToken = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAuthResetPasswordBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        email = getIntent().getStringExtra(EXTRA_EMAIL);
        if (email == null) {
            email = "";
        }
        recoveryAccessToken = getIntent().getStringExtra(EXTRA_RECOVERY_ACCESS_TOKEN);
        if (recoveryAccessToken == null) {
            recoveryAccessToken = "";
        }

        repository = new ForgotPasswordRepository(this);
        binding.btnM1Back.setOnClickListener(v -> finish());
        binding.btnM1FinishReset.setOnClickListener(v -> handleResetPassword());
    }

    private void handleResetPassword() {
        binding.tilM1NewPassword.setError(null);
        binding.tilM1ConfirmPassword.setError(null);

        String newPassword = binding.edtM1NewPassword.getText() != null
                ? binding.edtM1NewPassword.getText().toString() : "";
        String confirmPassword = binding.edtM1ConfirmPassword.getText() != null
                ? binding.edtM1ConfirmPassword.getText().toString() : "";

        if (!AuthValidator.isValidPassword(newPassword)) {
            binding.tilM1NewPassword.setError("Mật khẩu mới tối thiểu 8 ký tự");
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

        setLoading(true);
        repository.updatePasswordWithRecoveryToken(recoveryAccessToken, newPassword, new ResultCallback<Void>() {
            @Override
            public void onSuccess(Void data) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);
                Toast.makeText(ResetPasswordActivity.this, R.string.m1_reset_password_success, Toast.LENGTH_LONG).show();
                Intent loginIntent = new Intent(ResetPasswordActivity.this, LoginActivity.class);
                loginIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                if (!email.isEmpty()) {
                    loginIntent.putExtra(LoginActivity.EXTRA_PREFILL_EMAIL, email);
                }
                startActivity(loginIntent);
                finish();
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);
                Toast.makeText(ResetPasswordActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setLoading(boolean loading) {
        binding.btnM1FinishReset.setEnabled(!loading);
        binding.progressM1Reset.setVisibility(loading ? View.VISIBLE : View.GONE);
    }
}
