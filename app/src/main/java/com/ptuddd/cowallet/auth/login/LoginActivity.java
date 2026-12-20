package com.ptuddd.cowallet.auth.login;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.ptuddd.cowallet.R;
import com.ptuddd.cowallet.auth.AuthErrorParser;
import com.ptuddd.cowallet.auth.AuthValidator;
import com.ptuddd.cowallet.auth.GoogleOAuthHelper;
import com.ptuddd.cowallet.auth.forgot_password.ForgotPasswordActivity;
import com.ptuddd.cowallet.auth.register.RegisterActivity;
import com.ptuddd.cowallet.auth.verify_otp.VerifyOtpActivity;
import com.ptuddd.cowallet.auth.verify_otp.VerifyOtpRepository;
import com.ptuddd.cowallet.core.config.SupabaseConfig;
import com.ptuddd.cowallet.core.model.AuthResponse;
import com.ptuddd.cowallet.core.network.ResultCallback;
import com.ptuddd.cowallet.core.ui.MainActivity;
import com.ptuddd.cowallet.databinding.ActivityAuthLoginBinding;

public class LoginActivity extends AppCompatActivity {

    public static final String EXTRA_PREFILL_EMAIL = "extra_prefill_email";

    private ActivityAuthLoginBinding binding;
    private LoginRepository repository;
    private VerifyOtpRepository verifyOtpRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAuthLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = new LoginRepository(this);
        verifyOtpRepository = new VerifyOtpRepository(this);
        setupListeners();
        applyPrefillEmail(getIntent());
        handleOAuthIntent(getIntent());
    }

    @Override
    protected void onNewIntent(@NonNull Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        applyPrefillEmail(intent);
        handleOAuthIntent(intent);
    }

    private void applyPrefillEmail(Intent intent) {
        if (intent == null) {
            return;
        }
        String prefill = intent.getStringExtra(EXTRA_PREFILL_EMAIL);
        if (prefill != null && !prefill.trim().isEmpty()) {
            binding.edtM1Email.setText(prefill.trim());
            binding.edtM1Password.setText("");
            binding.edtM1Password.requestFocus();
        }
    }

    private void setupListeners() {
        binding.btnM1Login.setOnClickListener(v -> handleLogin());
        binding.btnM1GoogleLogin.setOnClickListener(v -> handleGoogleLogin());
        binding.tvM1ForgotPassword.setOnClickListener(v ->
                startActivity(new Intent(this, ForgotPasswordActivity.class))
        );
        binding.tvM1GoRegister.setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class))
        );
    }

    private void handleLogin() {
        binding.tilM1Email.setError(null);
        binding.tilM1Password.setError(null);

        String email = binding.edtM1Email.getText() != null
                ? binding.edtM1Email.getText().toString().trim() : "";
        String password = binding.edtM1Password.getText() != null
                ? binding.edtM1Password.getText().toString() : "";

        if (!AuthValidator.isValidEmail(email)) {
            binding.tilM1Email.setError("Gmail không hợp lệ");
            return;
        }
        if (!AuthValidator.isValidLoginPassword(password)) {
            binding.tilM1Password.setError("Mật khẩu tối thiểu 6 ký tự");
            return;
        }
        if (!SupabaseConfig.isConfigured()) {
            Toast.makeText(this, R.string.m1_error_supabase_config, Toast.LENGTH_LONG).show();
            return;
        }

        setLoading(true);
        repository.signIn(email, password, new ResultCallback<AuthResponse>() {
            @Override
            public void onSuccess(AuthResponse data) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);
                navigateToMain();
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);
                if (AuthErrorParser.isEmailNotConfirmed(message)) {
                    showUnconfirmedEmailDialog(email);
                } else {
                    Toast.makeText(LoginActivity.this, message, Toast.LENGTH_LONG).show();
                }
            }
        });
    }

    private void handleGoogleLogin() {
        if (!SupabaseConfig.isConfigured()) {
            Toast.makeText(this, R.string.m1_error_supabase_config, Toast.LENGTH_LONG).show();
            return;
        }
        GoogleOAuthHelper.launchGoogleSignIn(this);
    }

    private void handleOAuthIntent(Intent intent) {
        if (intent == null) {
            return;
        }
        Uri data = intent.getData();
        GoogleOAuthHelper.OAuthCallbackResult result = GoogleOAuthHelper.parseCallbackUri(data);
        if (result == null) {
            return;
        }
        intent.setData(null);

        if (result.errorMessage != null) {
            Toast.makeText(this, result.errorMessage, Toast.LENGTH_LONG).show();
            return;
        }

        setLoading(true);
        ResultCallback<AuthResponse> callback = new ResultCallback<AuthResponse>() {
            @Override
            public void onSuccess(AuthResponse auth) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);
                navigateToMain();
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);
                Toast.makeText(LoginActivity.this, message, Toast.LENGTH_LONG).show();
            }
        };

        if (result.authCode != null) {
            String verifier = GoogleOAuthHelper.consumeCodeVerifier(this);
            repository.completeGooglePkceLogin(result.authCode, verifier, callback);
        } else if (result.accessToken != null) {
            repository.completeGoogleImplicitLogin(result.accessToken, result.refreshToken, callback);
        }
    }

    private void showUnconfirmedEmailDialog(String email) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.m1_unconfirmed_email_title)
                .setMessage(R.string.m1_unconfirmed_email_message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.m1_btn_send_otp_now, (dialog, which) -> {
                    setLoading(true);
                    verifyOtpRepository.resendSignupOtp(email, new ResultCallback<Void>() {
                        @Override
                        public void onSuccess(Void unused) {
                            if (isFinishing() || isDestroyed()) {
                                return;
                            }
                            setLoading(false);
                            Intent otpIntent = new Intent(LoginActivity.this, VerifyOtpActivity.class);
                            otpIntent.putExtra(VerifyOtpActivity.EXTRA_EMAIL, email);
                            startActivity(otpIntent);
                        }

                        @Override
                        public void onError(String message) {
                            if (isFinishing() || isDestroyed()) {
                                return;
                            }
                            setLoading(false);
                            Toast.makeText(LoginActivity.this, message, Toast.LENGTH_LONG).show();
                        }
                    });
                })
                .show();
    }

    private void navigateToMain() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void setLoading(boolean loading) {
        binding.btnM1Login.setEnabled(!loading);
        binding.btnM1GoogleLogin.setEnabled(!loading);
        binding.progressM1Login.setVisibility(loading ? View.VISIBLE : View.GONE);
    }
}
