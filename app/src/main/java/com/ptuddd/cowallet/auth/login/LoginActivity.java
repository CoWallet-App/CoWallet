package com.ptuddd.cowallet.auth.login;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.ptuddd.cowallet.core.config.SupabaseConfig;
import com.ptuddd.cowallet.core.model.AuthResponse;
import com.ptuddd.cowallet.core.network.ResultCallback;
import com.ptuddd.cowallet.core.ui.MainActivity;
import com.ptuddd.cowallet.databinding.ActivityAuthLoginBinding;

/**
 * Màn hình Đăng nhập (nằm trong thư mục chức năng auth/login/).
 */
public class LoginActivity extends AppCompatActivity {

    private ActivityAuthLoginBinding binding;
    private LoginRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAuthLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = new LoginRepository(this);
        binding.btnM1Login.setOnClickListener(v -> handleLogin());
    }

    private void handleLogin() {
        String email = binding.edtM1Email.getText() != null
                ? binding.edtM1Email.getText().toString().trim() : "";
        String password = binding.edtM1Password.getText() != null
                ? binding.edtM1Password.getText().toString() : "";

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Vui lòng nhập đầy đủ Email và Mật khẩu", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!SupabaseConfig.isConfigured()) {
            Toast.makeText(this, "Chưa cấu hình SUPABASE_URL / ANON_KEY trong local.properties", Toast.LENGTH_LONG).show();
            return;
        }

        binding.btnM1Login.setEnabled(false);
        repository.signIn(email, password, new ResultCallback<AuthResponse>() {
            @Override
            public void onSuccess(AuthResponse data) {
                binding.btnM1Login.setEnabled(true);
                startActivity(new Intent(LoginActivity.this, MainActivity.class));
                finish();
            }

            @Override
            public void onError(String message) {
                binding.btnM1Login.setEnabled(true);
                Toast.makeText(LoginActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }
}
