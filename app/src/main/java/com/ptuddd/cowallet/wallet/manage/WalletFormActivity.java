package com.ptuddd.cowallet.wallet.manage;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.ptuddd.cowallet.R;
import com.ptuddd.cowallet.auth.AuthValidator;
import com.ptuddd.cowallet.core.config.SupabaseConfig;
import com.ptuddd.cowallet.core.model.Wallet;
import com.ptuddd.cowallet.core.network.ResultCallback;
import com.ptuddd.cowallet.core.utils.NavConstants;
import com.ptuddd.cowallet.databinding.ActivityWalletFormBinding;
import com.ptuddd.cowallet.wallet.WalletUiHelper;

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
    private String selectedType = WalletRepository.TYPE_CASH;
    private String selectedColorHex = COLOR_PALETTE[0];
    private final List<FrameLayout> colorSwatches = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityWalletFormBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = new WalletRepository(this);
        editingWalletId = getIntent().getStringExtra(NavConstants.EXTRA_WALLET_ID);

        WalletUiHelper.attachThousandFormatter(binding.edtWalletBalance, null);
        setupColorPicker();
        setupListeners();
        updateWalletTypeUI();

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
        binding.tvWalletTopSave.setOnClickListener(v -> handleSave());
        binding.btnWalletSave.setOnClickListener(v -> handleSave());
        binding.btnWalletDelete.setOnClickListener(v -> confirmDelete());

        binding.optionTypeCash.setOnClickListener(v -> selectWalletType(WalletRepository.TYPE_CASH));
        binding.optionTypeBank.setOnClickListener(v -> selectWalletType(WalletRepository.TYPE_BANK));
        binding.optionTypeEwallet.setOnClickListener(v -> selectWalletType(WalletRepository.TYPE_EWALLET));
    }

    private void selectWalletType(String type) {
        selectedType = type;
        updateWalletTypeUI();
    }

    private void updateWalletTypeUI() {
        boolean isCash = WalletRepository.TYPE_CASH.equals(selectedType);
        boolean isBank = WalletRepository.TYPE_BANK.equals(selectedType);
        boolean isEwallet = WalletRepository.TYPE_EWALLET.equals(selectedType);

        int activeText = ContextCompat.getColor(this, R.color.cw_primary);
        int normalText = ContextCompat.getColor(this, R.color.cw_text_primary);

        binding.optionTypeCash.setSelected(isCash);
        binding.checkTypeCash.setVisibility(isCash ? View.VISIBLE : View.GONE);
        binding.tvTypeCash.setTextColor(isCash ? activeText : normalText);

        binding.optionTypeBank.setSelected(isBank);
        binding.checkTypeBank.setVisibility(isBank ? View.VISIBLE : View.GONE);
        binding.tvTypeBank.setTextColor(isBank ? activeText : normalText);

        binding.optionTypeEwallet.setSelected(isEwallet);
        binding.checkTypeEwallet.setVisibility(isEwallet ? View.VISIBLE : View.GONE);
        binding.tvTypeEwallet.setTextColor(isEwallet ? activeText : normalText);
    }

    private void setupColorPicker() {
        binding.llWalletColorPicker.removeAllViews();
        colorSwatches.clear();

        int outerSizePx = dpToPx(42);
        int innerSizePx = dpToPx(34);
        int checkSizePx = dpToPx(18);
        int marginPx = dpToPx(10);

        for (String hex : COLOR_PALETTE) {
            FrameLayout outer = new FrameLayout(this);
            LinearLayout.LayoutParams outerParams = new LinearLayout.LayoutParams(outerSizePx, outerSizePx);
            outerParams.setMarginEnd(marginPx);
            outer.setLayoutParams(outerParams);
            outer.setTag(hex);

            View dot = new View(this);
            FrameLayout.LayoutParams dotParams = new FrameLayout.LayoutParams(innerSizePx, innerSizePx, Gravity.CENTER);
            dot.setLayoutParams(dotParams);
            outer.addView(dot);

            ImageView check = new ImageView(this);
            FrameLayout.LayoutParams checkParams = new FrameLayout.LayoutParams(checkSizePx, checkSizePx, Gravity.CENTER);
            check.setLayoutParams(checkParams);
            check.setImageResource(R.drawable.ic_m1_check);
            check.setImageTintList(ColorStateList.valueOf(Color.WHITE));
            check.setVisibility(View.GONE);
            outer.addView(check);

            outer.setOnClickListener(v -> {
                selectedColorHex = hex;
                refreshColorSwatches();
            });

            binding.llWalletColorPicker.addView(outer);
            colorSwatches.add(outer);
        }
        refreshColorSwatches();
    }

    private void refreshColorSwatches() {
        int ringStrokePx = dpToPx(2);
        int subtleBorderColor = ContextCompat.getColor(this, R.color.cw_outline);

        for (FrameLayout outer : colorSwatches) {
            String hex = (String) outer.getTag();
            int fillColor = Color.parseColor(hex);
            boolean selected = hex.equalsIgnoreCase(selectedColorHex);

            View dot = outer.getChildAt(0);
            ImageView check = (ImageView) outer.getChildAt(1);

            GradientDrawable dotDrawable = new GradientDrawable();
            dotDrawable.setShape(GradientDrawable.OVAL);
            dotDrawable.setColor(fillColor);
            if ("#1A2138".equalsIgnoreCase(hex)) {
                dotDrawable.setStroke(dpToPx(1), subtleBorderColor);
            }
            dot.setBackground(dotDrawable);

            if (selected) {
                GradientDrawable halo = new GradientDrawable();
                halo.setShape(GradientDrawable.OVAL);
                halo.setColor(Color.TRANSPARENT);
                halo.setStroke(ringStrokePx, fillColor);
                outer.setBackground(halo);
                check.setVisibility(View.VISIBLE);
            } else {
                outer.setBackground(null);
                check.setVisibility(View.GONE);
            }
        }
    }

    private void loadWalletDetail(String walletId) {
        setLoading(true);
        repository.getWalletById(walletId, new ResultCallback<Wallet>() {
            @Override
            public void onSuccess(Wallet wallet) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);
                bindWallet(wallet);
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);
                Toast.makeText(WalletFormActivity.this, message, Toast.LENGTH_LONG).show();
                finish();
            }
        });
    }

    private void bindWallet(Wallet wallet) {
        binding.edtWalletName.setText(wallet.name);
        binding.edtWalletBalance.setText(WalletUiHelper.formatGrouping(wallet.balance));

        if (WalletRepository.TYPE_BANK.equals(wallet.type)) {
            selectedType = WalletRepository.TYPE_BANK;
        } else if (WalletRepository.TYPE_EWALLET.equals(wallet.type)) {
            selectedType = WalletRepository.TYPE_EWALLET;
        } else {
            selectedType = WalletRepository.TYPE_CASH;
        }
        updateWalletTypeUI();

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

        String icon = resolveIconName(selectedType);

        setLoading(true);
        ResultCallback<Wallet> callback = new ResultCallback<Wallet>() {
            @Override
            public void onSuccess(Wallet data) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);
                Toast.makeText(WalletFormActivity.this, R.string.m1_wallet_saved, Toast.LENGTH_SHORT).show();
                setResult(RESULT_OK);
                finish();
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);
                Toast.makeText(WalletFormActivity.this, message, Toast.LENGTH_LONG).show();
            }
        };

        if (editingWalletId != null && !editingWalletId.isEmpty()) {
            repository.updateWallet(editingWalletId, name, selectedType, balance, icon, selectedColorHex, callback);
        } else {
            repository.createWallet(name, selectedType, balance, icon, selectedColorHex, callback);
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
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);
                Toast.makeText(WalletFormActivity.this, R.string.m1_wallet_deleted, Toast.LENGTH_SHORT).show();
                setResult(RESULT_OK);
                finish();
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);
                Toast.makeText(WalletFormActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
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
        binding.tvWalletTopSave.setEnabled(!loading);
        binding.btnWalletDelete.setEnabled(!loading);
        binding.progressWalletForm.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }
}
