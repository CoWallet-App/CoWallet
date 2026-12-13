package com.ptuddd.cowallet.wallet.manage;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.ptuddd.cowallet.R;
import com.ptuddd.cowallet.auth.AuthValidator;
import com.ptuddd.cowallet.core.config.SupabaseConfig;
import com.ptuddd.cowallet.core.model.Wallet;
import com.ptuddd.cowallet.core.network.ResultCallback;
import com.ptuddd.cowallet.core.utils.NavConstants;
import com.ptuddd.cowallet.databinding.ActivityWalletFormBinding;

import java.util.ArrayList;
import java.util.List;

public class WalletFormActivity extends AppCompatActivity {

    private static final String[] COLOR_PALETTE = {
            "#FF628B",
            "#FFB800",
            "#4A7EFF",
            "#1A2138",
            "#7C3AED",
            "#16A34A"
    };

    private ActivityWalletFormBinding binding;
    private WalletRepository repository;
    private String editingWalletId;
    private String selectedColorHex = COLOR_PALETTE[0];
    private final List<View> colorSwatches = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityWalletFormBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = new WalletRepository(this);
        editingWalletId = getIntent().getStringExtra(NavConstants.EXTRA_WALLET_ID);

        setupColorPicker();
        setupListeners();

        if (editingWalletId != null && !editingWalletId.isEmpty()) {
            binding.tvWalletFormTitle.setText(R.string.m1_wallet_edit_title);
            binding.btnWalletDelete.setVisibility(View.VISIBLE);
            loadWalletDetail(editingWalletId);
        } else {
            binding.edtWalletBalance.setText("0");
        }
    }

    private void setupListeners() {
        binding.btnWalletBack.setOnClickListener(v -> finish());
        binding.btnWalletSave.setOnClickListener(v -> handleSave());
        binding.btnWalletDelete.setOnClickListener(v -> confirmDelete());
    }

    private void setupColorPicker() {
        binding.llWalletColorPicker.removeAllViews();
        colorSwatches.clear();

        int sizePx = dpToPx(34);
        int marginPx = dpToPx(10);

        for (String hex : COLOR_PALETTE) {
            View dot = new View(this);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(sizePx, sizePx);
            params.setMarginEnd(marginPx);
            dot.setLayoutParams(params);
            dot.setTag(hex);
            dot.setOnClickListener(v -> {
                selectedColorHex = hex;
                refreshColorSwatches();
            });
            binding.llWalletColorPicker.addView(dot);
            colorSwatches.add(dot);
        }
        refreshColorSwatches();
    }

    private void refreshColorSwatches() {
        int strokePx = dpToPx(3);
        int borderColor = getColor(R.color.cw_text_primary);
        for (View dot : colorSwatches) {
            String hex = (String) dot.getTag();
            GradientDrawable drawable = new GradientDrawable();
            drawable.setShape(GradientDrawable.OVAL);
            drawable.setColor(Color.parseColor(hex));
            if (hex.equalsIgnoreCase(selectedColorHex)) {
                drawable.setStroke(strokePx, borderColor);
            }
            dot.setBackground(drawable);
        }
    }

    private void loadWalletDetail(String walletId) {
        setLoading(true);
        repository.getWalletById(walletId, new ResultCallback<Wallet>() {
            @Override
            public void onSuccess(Wallet wallet) {
                setLoading(false);
                bindWallet(wallet);
            }

            @Override
            public void onError(String message) {
                setLoading(false);
                Toast.makeText(WalletFormActivity.this, message, Toast.LENGTH_LONG).show();
                finish();
            }
        });
    }

    private void bindWallet(Wallet wallet) {
        binding.edtWalletName.setText(wallet.name);
        binding.edtWalletBalance.setText(String.valueOf(wallet.balance));

        if (WalletRepository.TYPE_BANK.equals(wallet.type)) {
            binding.chipTypeBank.setChecked(true);
        } else if (WalletRepository.TYPE_EWALLET.equals(wallet.type)) {
            binding.chipTypeEwallet.setChecked(true);
        } else {
            binding.chipTypeCash.setChecked(true);
        }

        if (wallet.colorHex != null && !wallet.colorHex.isEmpty()) {
            selectedColorHex = wallet.colorHex;
            refreshColorSwatches();
        }
    }

    private void handleSave() {
        binding.tilWalletName.setError(null);
        binding.tilWalletBalance.setError(null);

        String name = binding.edtWalletName.getText() != null
                ? binding.edtWalletName.getText().toString().trim() : "";
        String balanceRaw = binding.edtWalletBalance.getText() != null
                ? binding.edtWalletBalance.getText().toString().trim() : "";

        if (!AuthValidator.isNonBlank(name)) {
            binding.tilWalletName.setError("Vui lòng nhập tên ví");
            return;
        }

        long balance = balanceRaw.isEmpty() ? 0L : AuthValidator.parseAmount(balanceRaw);
        if (balance < 0L) {
            binding.tilWalletBalance.setError("Số dư không hợp lệ");
            return;
        }

        if (!SupabaseConfig.isConfigured()) {
            Toast.makeText(this, R.string.m1_error_supabase_config, Toast.LENGTH_LONG).show();
            return;
        }

        String type = resolveSelectedType();
        String icon = resolveIconName(type);

        setLoading(true);
        ResultCallback<Wallet> callback = new ResultCallback<Wallet>() {
            @Override
            public void onSuccess(Wallet data) {
                setLoading(false);
                Toast.makeText(WalletFormActivity.this, R.string.m1_wallet_saved, Toast.LENGTH_SHORT).show();
                setResult(RESULT_OK);
                finish();
            }

            @Override
            public void onError(String message) {
                setLoading(false);
                Toast.makeText(WalletFormActivity.this, message, Toast.LENGTH_LONG).show();
            }
        };

        if (editingWalletId != null && !editingWalletId.isEmpty()) {
            repository.updateWallet(editingWalletId, name, type, balance, icon, selectedColorHex, callback);
        } else {
            repository.createWallet(name, type, balance, icon, selectedColorHex, callback);
        }
    }

    private void confirmDelete() {
        if (editingWalletId == null || editingWalletId.isEmpty()) {
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.m1_delete_wallet_title)
                .setMessage(R.string.m1_delete_wallet_message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.m1_btn_delete_wallet, (dialog, which) -> executeDelete())
                .show();
    }

    private void executeDelete() {
        setLoading(true);
        repository.deleteWallet(editingWalletId, new ResultCallback<Void>() {
            @Override
            public void onSuccess(Void data) {
                setLoading(false);
                Toast.makeText(WalletFormActivity.this, R.string.m1_wallet_deleted, Toast.LENGTH_SHORT).show();
                setResult(RESULT_OK);
                finish();
            }

            @Override
            public void onError(String message) {
                setLoading(false);
                Toast.makeText(WalletFormActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private String resolveSelectedType() {
        int checkedId = binding.chipGroupWalletType.getCheckedChipId();
        if (checkedId == R.id.chipTypeBank) {
            return WalletRepository.TYPE_BANK;
        }
        if (checkedId == R.id.chipTypeEwallet) {
            return WalletRepository.TYPE_EWALLET;
        }
        return WalletRepository.TYPE_CASH;
    }

    private String resolveIconName(String type) {
        if (WalletRepository.TYPE_BANK.equals(type)) {
            return "bank";
        }
        if (WalletRepository.TYPE_EWALLET.equals(type)) {
            return "ewallet";
        }
        return "cash";
    }

    private void setLoading(boolean loading) {
        binding.btnWalletSave.setEnabled(!loading);
        binding.btnWalletDelete.setEnabled(!loading);
        binding.progressWalletForm.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }
}
