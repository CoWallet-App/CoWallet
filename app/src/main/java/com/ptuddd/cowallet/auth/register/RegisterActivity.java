package com.ptuddd.cowallet.auth.register;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.ptuddd.cowallet.R;
import com.ptuddd.cowallet.auth.AuthValidator;
import com.ptuddd.cowallet.auth.verify_otp.VerifyOtpActivity;
import com.ptuddd.cowallet.core.config.SupabaseConfig;
import com.ptuddd.cowallet.core.network.ResultCallback;
import com.ptuddd.cowallet.core.ui.MainActivity;
import com.ptuddd.cowallet.databinding.ActivityAuthRegisterBinding;
import com.ptuddd.cowallet.profile.terms.TermsPolicyActivity;

public class RegisterActivity extends AppCompatActivity {

    private ActivityAuthRegisterBinding binding;
    private RegisterRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAuthRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = new RegisterRepository(this);
        setupTermsText();
        setupListeners();
    }

    private void setupTermsText() {
        String prefix = getString(R.string.m1_terms_prefix);
        String highlight = getString(R.string.m1_terms_highlight);
        SpannableStringBuilder spannable = new SpannableStringBuilder(prefix + highlight);
        int start = prefix.length();
        int end = spannable.length();
        spannable.setSpan(
                new ForegroundColorSpan(ContextCompat.getColor(this, R.color.cw_primary)),
                start,
                end,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        );
        spannable.setSpan(
                new StyleSpan(Typeface.BOLD),
                start,
                end,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        );
        binding.tvM1TermsText.setText(spannable);
    }

    private void setupListeners() {
        binding.btnM1Back.setOnClickListener(v -> finish());
        binding.tvM1GoLogin.setOnClickListener(v -> finish());
        binding.tvM1TermsText.setOnClickListener(v -> showTermsDialog());
        binding.btnM1Register.setOnClickListener(v -> handleRegister());
    }

    private void showTermsDialog() {
        startActivity(new Intent(this, TermsPolicyActivity.class));
    }

    private void handleRegister() {
        binding.tilM1FullName.setError(null);
        binding.tilM1Email.setError(null);
        binding.tilM1Password.setError(null);
        binding.tilM1ConfirmPassword.setError(null);

        String fullName = binding.edtM1FullName.getText() != null
                ? binding.edtM1FullName.getText().toString().trim() : "";
        String email = binding.edtM1Email.getText() != null
                ? binding.edtM1Email.getText().toString().trim() : "";
        String password = binding.edtM1Password.getText() != null
                ? binding.edtM1Password.getText().toString() : "";
        String confirmPassword = binding.edtM1ConfirmPassword.getText() != null
                ? binding.edtM1ConfirmPassword.getText().toString() : "";

        if (!AuthValidator.isNonBlank(fullName)) {
            binding.tilM1FullName.setError("Vui lòng nhập họ và tên");
            return;
        }
        if (!AuthValidator.isValidEmail(email)) {
            binding.tilM1Email.setError("Gmail không hợp lệ");
            return;
        }
        if (!AuthValidator.isValidPassword(password)) {
            binding.tilM1Password.setError("Mật khẩu tối thiểu 8 ký tự");
            return;
        }
        if (!AuthValidator.passwordsMatch(password, confirmPassword)) {
            binding.tilM1ConfirmPassword.setError("Mật khẩu xác nhận không khớp");
            return;
        }
        if (!binding.cbM1AgreeTerms.isChecked()) {
            Toast.makeText(this, R.string.m1_terms_error, Toast.LENGTH_SHORT).show();
            return;
        }
        if (!SupabaseConfig.isConfigured()) {
            Toast.makeText(this, R.string.m1_error_supabase_config, Toast.LENGTH_LONG).show();
            return;
        }

        setLoading(true);
        repository.signUp(fullName, email, password, new ResultCallback<RegisterRepository.RegisterResult>() {
            @Override
            public void onSuccess(RegisterRepository.RegisterResult data) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);
                if (data.sessionActive) {
                    Intent intent = new Intent(RegisterActivity.this, MainActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                } else {
                    Toast.makeText(RegisterActivity.this, R.string.m1_register_verify_email, Toast.LENGTH_SHORT).show();
                    Intent otpIntent = new Intent(RegisterActivity.this, VerifyOtpActivity.class);
                    otpIntent.putExtra(VerifyOtpActivity.EXTRA_EMAIL, email);
                    otpIntent.putExtra(VerifyOtpActivity.EXTRA_FULL_NAME, fullName);
                    startActivity(otpIntent);
                }
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);
                Toast.makeText(RegisterActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setLoading(boolean loading) {
        binding.btnM1Register.setEnabled(!loading);
        binding.progressM1Register.setVisibility(loading ? View.VISIBLE : View.GONE);
    }
}
