package com.ptuddd.cowallet.auth.verify_otp;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.ptuddd.cowallet.R;
import com.ptuddd.cowallet.auth.AuthValidator;
import com.ptuddd.cowallet.auth.forgot_password.ForgotPasswordRepository;
import com.ptuddd.cowallet.auth.forgot_password.ResetPasswordActivity;
import com.ptuddd.cowallet.core.config.SupabaseConfig;
import com.ptuddd.cowallet.core.model.AuthResponse;
import com.ptuddd.cowallet.core.network.ResultCallback;
import com.ptuddd.cowallet.core.ui.MainActivity;
import com.ptuddd.cowallet.databinding.ActivityAuthVerifyOtpBinding;

import java.util.Locale;

public class VerifyOtpActivity extends AppCompatActivity {

    public static final String EXTRA_EMAIL = "extra_email";
    public static final String EXTRA_FULL_NAME = "extra_full_name";
    public static final String EXTRA_MODE = "extra_mode";
    public static final String MODE_SIGNUP = "signup";
    public static final String MODE_RECOVERY = "recovery";
    private static final long RESEND_COUNTDOWN_MS = 60_000L;

    private ActivityAuthVerifyOtpBinding binding;
    private VerifyOtpRepository repository;
    private ForgotPasswordRepository forgotPasswordRepository;
    private EditText[] otpBoxes;
    private String email = "";
    private String fullName = "";
    private String mode = MODE_SIGNUP;
    private CountDownTimer countdownTimer;
    private boolean canResend = false;
    private boolean isUpdatingOtp = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAuthVerifyOtpBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        email = getIntent().getStringExtra(EXTRA_EMAIL);
        if (email == null) {
            email = "";
        }
        fullName = getIntent().getStringExtra(EXTRA_FULL_NAME);
        if (fullName == null) {
            fullName = "";
        }
        String intentMode = getIntent().getStringExtra(EXTRA_MODE);
        if (MODE_RECOVERY.equals(intentMode)) {
            mode = MODE_RECOVERY;
        }

        repository = new VerifyOtpRepository(this);
        forgotPasswordRepository = new ForgotPasswordRepository(this);
        otpBoxes = new EditText[]{
                binding.edtM1Otp1,
                binding.edtM1Otp2,
                binding.edtM1Otp3,
                binding.edtM1Otp4,
                binding.edtM1Otp5,
                binding.edtM1Otp6
        };

        applyModeLabels();
        binding.tvM1OtpEmail.setText(email);
        setupOtpInputs();
        setupListeners();
        startResendCountdown();
        otpBoxes[0].requestFocus();
    }

    private void applyModeLabels() {
        if (MODE_RECOVERY.equals(mode)) {
            binding.tvM1OtpTitle.setText(R.string.m1_otp_recovery_title);
            binding.tvM1OtpSubtitle.setText(R.string.m1_otp_recovery_subtitle);
            binding.btnM1VerifyOtp.setText(R.string.m1_btn_verify_recovery_otp);
        } else {
            binding.tvM1OtpTitle.setText(R.string.m1_otp_title);
            binding.tvM1OtpSubtitle.setText(R.string.m1_otp_subtitle);
            binding.btnM1VerifyOtp.setText(R.string.m1_btn_verify_otp);
        }
    }

    private void setupOtpInputs() {
        for (int i = 0; i < otpBoxes.length; i++) {
            final int index = i;
            EditText box = otpBoxes[i];

            box.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                }

                @Override
                public void afterTextChanged(Editable s) {
                    if (isUpdatingOtp) {
                        return;
                    }
                    binding.tvM1OtpError.setVisibility(View.GONE);
                    String digits = s.toString().replaceAll("\\D", "");

                    isUpdatingOtp = true;
                    if (digits.length() > 1) {
                        distributeDigits(index, digits);
                    } else {
                        if (!s.toString().equals(digits)) {
                            s.replace(0, s.length(), digits);
                        }
                        box.setSelected(!digits.isEmpty());
                        if (digits.length() == 1 && index < otpBoxes.length - 1) {
                            otpBoxes[index + 1].requestFocus();
                            otpBoxes[index + 1].setSelection(otpBoxes[index + 1].length());
                        }
                    }
                    isUpdatingOtp = false;
                }
            });

            box.setOnKeyListener((v, keyCode, event) -> {
                if (keyCode == KeyEvent.KEYCODE_DEL
                        && event.getAction() == KeyEvent.ACTION_DOWN
                        && box.getText().length() == 0
                        && index > 0) {
                    EditText prev = otpBoxes[index - 1];
                    isUpdatingOtp = true;
                    prev.setText("");
                    prev.setSelected(false);
                    isUpdatingOtp = false;
                    prev.requestFocus();
                    return true;
                }
                return false;
            });

            if (i == otpBoxes.length - 1) {
                box.setOnEditorActionListener((v, actionId, event) -> {
                    if (actionId == EditorInfo.IME_ACTION_DONE) {
                        handleVerifyOtp();
                        return true;
                    }
                    return false;
                });
            }
        }
    }

    private void distributeDigits(int startIndex, String digits) {
        int cursor = startIndex;
        for (int j = 0; j < digits.length() && cursor < otpBoxes.length; j++, cursor++) {
            String ch = String.valueOf(digits.charAt(j));
            otpBoxes[cursor].setText(ch);
            otpBoxes[cursor].setSelected(true);
            otpBoxes[cursor].setSelection(1);
        }
        int focusIndex = Math.min(cursor, otpBoxes.length - 1);
        otpBoxes[focusIndex].requestFocus();
        otpBoxes[focusIndex].setSelection(otpBoxes[focusIndex].length());
    }

    private void setupListeners() {
        binding.btnM1Back.setOnClickListener(v -> finish());
        binding.btnM1VerifyOtp.setOnClickListener(v -> handleVerifyOtp());
        binding.tvM1ResendOtp.setOnClickListener(v -> handleResendOtp());
    }

    private void handleVerifyOtp() {
        binding.tvM1OtpError.setVisibility(View.GONE);
        String code = collectOtpCode();

        if (!AuthValidator.isValidOtpCode(code)) {
            showOtpError(getString(R.string.m1_otp_invalid));
            return;
        }
        if (!SupabaseConfig.isConfigured()) {
            Toast.makeText(this, R.string.m1_error_supabase_config, Toast.LENGTH_LONG).show();
            return;
        }

        setLoading(true);
        if (MODE_RECOVERY.equals(mode)) {
            forgotPasswordRepository.verifyRecoveryOtp(email, code, new ResultCallback<AuthResponse>() {
                @Override
                public void onSuccess(AuthResponse data) {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    setLoading(false);
                    Intent resetIntent = new Intent(VerifyOtpActivity.this, ResetPasswordActivity.class);
                    resetIntent.putExtra(ResetPasswordActivity.EXTRA_EMAIL, email);
                    resetIntent.putExtra(ResetPasswordActivity.EXTRA_RECOVERY_ACCESS_TOKEN, data.accessToken);
                    startActivity(resetIntent);
                    finish();
                }

                @Override
                public void onError(String message) {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    setLoading(false);
                    showOtpError(message);
                }
            });
            return;
        }

        repository.verifySignupOtp(email, code, fullName, new ResultCallback<AuthResponse>() {
            @Override
            public void onSuccess(AuthResponse data) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);
                Toast.makeText(VerifyOtpActivity.this, R.string.m1_otp_verified_welcome, Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(VerifyOtpActivity.this, MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);
                showOtpError(message);
            }
        });
    }

    private void handleResendOtp() {
        if (!canResend) {
            return;
        }
        if (!SupabaseConfig.isConfigured()) {
            Toast.makeText(this, R.string.m1_error_supabase_config, Toast.LENGTH_LONG).show();
            return;
        }

        setLoading(true);
        ResultCallback<Void> resendCallback = new ResultCallback<Void>() {
            @Override
            public void onSuccess(Void data) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);
                Toast.makeText(VerifyOtpActivity.this, R.string.m1_otp_resent, Toast.LENGTH_SHORT).show();
                startResendCountdown();
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);
                showOtpError(message);
            }
        };

        if (MODE_RECOVERY.equals(mode)) {
            forgotPasswordRepository.sendResetEmail(email, resendCallback);
        } else {
            repository.resendSignupOtp(email, resendCallback);
        }
    }

    private String collectOtpCode() {
        StringBuilder builder = new StringBuilder(6);
        for (EditText box : otpBoxes) {
            if (box.getText() != null) {
                builder.append(box.getText().toString().trim());
            }
        }
        return builder.toString();
    }

    private void showOtpError(String message) {
        binding.tvM1OtpError.setText(message);
        binding.tvM1OtpError.setVisibility(View.VISIBLE);
    }

    private void startResendCountdown() {
        if (countdownTimer != null) {
            countdownTimer.cancel();
        }
        canResend = false;
        binding.tvM1ResendOtp.setEnabled(false);
        binding.tvM1ResendOtp.setTextColor(ContextCompat.getColor(this, R.color.cw_text_secondary));

        countdownTimer = new CountDownTimer(RESEND_COUNTDOWN_MS, 1000L) {
            @Override
            public void onTick(long millisUntilFinished) {
                long seconds = (millisUntilFinished + 999L) / 1000L;
                String formatted = String.format(Locale.US, "00:%02d", seconds);
                binding.tvM1OtpCountdown.setText(getString(R.string.m1_otp_countdown, formatted));
            }

            @Override
            public void onFinish() {
                canResend = true;
                binding.tvM1OtpCountdown.setText(R.string.m1_otp_ready_resend);
                binding.tvM1ResendOtp.setEnabled(true);
                binding.tvM1ResendOtp.setTextColor(ContextCompat.getColor(VerifyOtpActivity.this, R.color.cw_primary));
            }
        }.start();
    }

    private void setLoading(boolean loading) {
        binding.btnM1VerifyOtp.setEnabled(!loading);
        binding.tvM1ResendOtp.setEnabled(!loading && canResend);
        binding.progressM1VerifyOtp.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void onDestroy() {
        if (countdownTimer != null) {
            countdownTimer.cancel();
        }
        super.onDestroy();
    }
}
