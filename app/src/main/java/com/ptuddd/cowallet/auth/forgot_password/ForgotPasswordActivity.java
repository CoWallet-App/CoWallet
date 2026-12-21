package com.ptuddd.cowallet.auth.forgot_password;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.ptuddd.cowallet.R;
import com.ptuddd.cowallet.auth.AuthValidator;
import com.ptuddd.cowallet.auth.verify_otp.VerifyOtpActivity;
import com.ptuddd.cowallet.core.config.SupabaseConfig;
import com.ptuddd.cowallet.core.network.ResultCallback;
import com.ptuddd.cowallet.databinding.ActivityAuthForgotPasswordBinding;

public class ForgotPasswordActivity extends AppCompatActivity {

    private ActivityAuthForgotPasswordBinding binding;
    private ForgotPasswordRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAuthForgotPasswordBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = new ForgotPasswordRepository(this);
        binding.btnM1Back.setOnClickListener(v -> finish());
        binding.tvM1BackToLogin.setOnClickListener(v -> finish());
        binding.btnM1SendReset.setOnClickListener(v -> handleResetPassword());
    }

    private void handleResetPassword() {
        binding.tilM1Email.setError(null);

        String email = binding.edtM1Email.getText() != null
                ? binding.edtM1Email.getText().toString().trim() : "";

        if (!AuthValidator.isValidEmail(email)) {
            binding.tilM1Email.setError("Gmail không hợp lệ");
            return;
        }
        if (!SupabaseConfig.isConfigured()) {
            Toast.makeText(this, R.string.m1_error_supabase_config, Toast.LENGTH_LONG).show();
            return;
        }

        setLoading(true);
        repository.sendResetEmail(email, new ResultCallback<Void>() {
            @Override
            public void onSuccess(Void data) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);
                Toast.makeText(ForgotPasswordActivity.this, R.string.m1_reset_email_sent, Toast.LENGTH_SHORT).show();
                Intent otpIntent = new Intent(ForgotPasswordActivity.this, VerifyOtpActivity.class);
                otpIntent.putExtra(VerifyOtpActivity.EXTRA_EMAIL, email);
                otpIntent.putExtra(VerifyOtpActivity.EXTRA_MODE, VerifyOtpActivity.MODE_RECOVERY);
                startActivity(otpIntent);
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);
                Toast.makeText(ForgotPasswordActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setLoading(boolean loading) {
        binding.btnM1SendReset.setEnabled(!loading);
        binding.progressM1Forgot.setVisibility(loading ? View.VISIBLE : View.GONE);
    }
}
