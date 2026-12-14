package com.ptuddd.cowallet.profile.terms;

import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.ptuddd.cowallet.R;
import com.ptuddd.cowallet.databinding.ActivityProfileTermsBinding;

/**
 * Trang phụ 3: Điều khoản sử dụng & Chính sách bảo mật CoWallet (Module 1).
 */
public class TermsPolicyActivity extends AppCompatActivity {

    private ActivityProfileTermsBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityProfileTermsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnTermsBack.setOnClickListener(v -> finish());
        binding.btnTermsAgree.setOnClickListener(v -> {
            Toast.makeText(this, R.string.m1_terms_agreed_toast, Toast.LENGTH_SHORT).show();
            setResult(RESULT_OK);
            finish();
        });
    }
}
