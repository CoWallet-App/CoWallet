package com.ptuddd.cowallet.wallet.transfer;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.ptuddd.cowallet.R;
import com.ptuddd.cowallet.auth.AuthValidator;
import com.ptuddd.cowallet.core.config.SupabaseConfig;
import com.ptuddd.cowallet.core.model.Wallet;
import com.ptuddd.cowallet.core.network.ResultCallback;
import com.ptuddd.cowallet.core.utils.CurrencyUtils;
import com.ptuddd.cowallet.databinding.ActivityWalletTransferBinding;
import com.ptuddd.cowallet.wallet.WalletUiHelper;
import com.ptuddd.cowallet.wallet.manage.WalletRepository;

import java.util.ArrayList;
import java.util.List;

public class WalletTransferActivity extends AppCompatActivity {

    private ActivityWalletTransferBinding binding;
    private WalletRepository walletRepository;
    private WalletTransferRepository transferRepository;
    private final List<Wallet> wallets = new ArrayList<>();
    private int fromIndex = -1;
    private int toIndex = -1;
    private boolean swapRotated = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityWalletTransferBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        walletRepository = new WalletRepository(this);
        transferRepository = new WalletTransferRepository(this);

        WalletUiHelper.attachThousandFormatter(binding.edtTransferAmount, this::refreshQuickChipStates);
        setupListeners();
        loadWallets();
    }

    private void setupListeners() {
        binding.btnTransferBack.setOnClickListener(v -> finish());
        binding.tvTransferTopConfirm.setOnClickListener(v -> handleTransfer());
        binding.btnConfirmTransfer.setOnClickListener(v -> handleTransfer());
        binding.btnSwapWallets.setOnClickListener(v -> swapWallets());

        binding.cardFromWallet.setOnClickListener(v -> {
            if (wallets.isEmpty()) {
                return;
            }
            String currentId = fromIndex >= 0 && fromIndex < wallets.size() ? wallets.get(fromIndex).id : null;
            WalletUiHelper.showWalletPickerSheet(
                    this,
                    getString(R.string.m1_hint_from_wallet),
                    wallets,
                    currentId,
                    (wallet, index) -> {
                        fromIndex = index;
                        renderSelectedWallets();
                        refreshQuickChipStates();
                    }
            );
        });

        binding.cardToWallet.setOnClickListener(v -> {
            if (wallets.isEmpty()) {
                return;
            }
            String currentId = toIndex >= 0 && toIndex < wallets.size() ? wallets.get(toIndex).id : null;
            WalletUiHelper.showWalletPickerSheet(
                    this,
                    getString(R.string.m1_hint_to_wallet),
                    wallets,
                    currentId,
                    (wallet, index) -> {
                        toIndex = index;
                        binding.tvToWalletError.setVisibility(View.GONE);
                        renderSelectedWallets();
                    }
            );
        });

        binding.chipQuick100k.setOnClickListener(v -> setTransferAmount(100_000L));
        binding.chipQuick500k.setOnClickListener(v -> setTransferAmount(500_000L));
        binding.chipQuick1m.setOnClickListener(v -> setTransferAmount(1_000_000L));
        binding.chipQuickAll.setOnClickListener(v -> {
            if (fromIndex >= 0 && fromIndex < wallets.size()) {
                long available = Math.max(0L, wallets.get(fromIndex).balance);
                setTransferAmount(available);
            }
        });
    }

    private void setTransferAmount(long amount) {
        binding.edtTransferAmount.setText(WalletUiHelper.formatGrouping(amount));
        if (binding.edtTransferAmount.getText() != null) {
            binding.edtTransferAmount.setSelection(binding.edtTransferAmount.getText().length());
        }
        refreshQuickChipStates();
    }

    private void loadWallets() {
        setLoading(true);
        walletRepository.getMyWallets(new ResultCallback<List<Wallet>>() {
            @Override
            public void onSuccess(List<Wallet> data) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);
                wallets.clear();
                wallets.addAll(data);
                bindWallets();
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);
                Toast.makeText(WalletTransferActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void bindWallets() {
        if (wallets.size() < 2) {
            binding.btnConfirmTransfer.setEnabled(false);
            binding.tvTransferTopConfirm.setEnabled(false);
            Toast.makeText(this, R.string.m1_transfer_need_two_wallets, Toast.LENGTH_LONG).show();
            if (wallets.size() == 1) {
                fromIndex = 0;
                toIndex = -1;
                renderSelectedWallets();
            }
            return;
        }

        fromIndex = 0;
        toIndex = 1;
        binding.btnConfirmTransfer.setEnabled(true);
        binding.tvTransferTopConfirm.setEnabled(true);
        renderSelectedWallets();
        refreshQuickChipStates();
    }

    private void swapWallets() {
        if (wallets.size() < 2 || fromIndex < 0 || toIndex < 0) {
            return;
        }
        swapRotated = !swapRotated;
        binding.btnSwapWallets.animate().rotation(swapRotated ? 180f : 0f).setDuration(200).start();

        int temp = fromIndex;
        fromIndex = toIndex;
        toIndex = temp;
        binding.tvToWalletError.setVisibility(View.GONE);
        renderSelectedWallets();
        refreshQuickChipStates();
    }

    private void renderSelectedWallets() {
        if (fromIndex >= 0 && fromIndex < wallets.size()) {
            Wallet from = wallets.get(fromIndex);
            binding.tvFromWalletName.setText(from.name);
            binding.tvFromWalletBalance.setText("Số dư: " + CurrencyUtils.formatVnd(from.balance));
            WalletUiHelper.bindWalletIcon(this, binding.flFromWalletIconBg, binding.imgFromWalletIcon, from);
        }
        if (toIndex >= 0 && toIndex < wallets.size()) {
            Wallet to = wallets.get(toIndex);
            binding.tvToWalletName.setText(to.name);
            binding.tvToWalletBalance.setText("Số dư: " + CurrencyUtils.formatVnd(to.balance));
            WalletUiHelper.bindWalletIcon(this, binding.flToWalletIconBg, binding.imgToWalletIcon, to);
        }
    }

    private void refreshQuickChipStates() {
        String raw = binding.edtTransferAmount.getText() != null
                ? binding.edtTransferAmount.getText().toString().trim() : "";
        long current = AuthValidator.parseAmount(raw);
        long available = (fromIndex >= 0 && fromIndex < wallets.size())
                ? Math.max(0L, wallets.get(fromIndex).balance) : -1L;

        applyChipState(binding.chipQuick100k, binding.tvQuick100k, binding.checkQuick100k, current == 100_000L);
        applyChipState(binding.chipQuick500k, binding.tvQuick500k, binding.checkQuick500k, current == 500_000L);
        applyChipState(binding.chipQuick1m, binding.tvQuick1m, binding.checkQuick1m, current == 1_000_000L);
        boolean isAll = available > 0L
                && current == available
                && current != 100_000L
                && current != 500_000L
                && current != 1_000_000L;
        applyChipState(binding.chipQuickAll, binding.tvQuickAll, binding.checkQuickAll, isAll);
    }

    private void applyChipState(LinearLayout chip, TextView label, ImageView check, boolean selected) {
        chip.setSelected(selected);
        check.setVisibility(selected ? View.VISIBLE : View.GONE);
        label.setTextColor(ContextCompat.getColor(
                this,
                selected ? R.color.cw_primary : R.color.cw_text_primary
        ));
    }

    private void handleTransfer() {
        binding.tvToWalletError.setVisibility(View.GONE);
        binding.tilTransferAmount.setError(null);

        if (wallets.size() < 2 || fromIndex < 0 || toIndex < 0) {
            Toast.makeText(this, R.string.m1_transfer_need_two_wallets, Toast.LENGTH_SHORT).show();
            return;
        }

        Wallet fromWallet = wallets.get(fromIndex);
        Wallet toWallet = wallets.get(toIndex);

        if (fromWallet.id.equals(toWallet.id)) {
            binding.tvToWalletError.setText("Ví đích phải khác ví nguồn");
            binding.tvToWalletError.setVisibility(View.VISIBLE);
            return;
        }

        String amountRaw = binding.edtTransferAmount.getText() != null
                ? binding.edtTransferAmount.getText().toString().trim() : "";
        long amount = AuthValidator.parseAmount(amountRaw);
        if (amount <= 0L) {
            binding.tilTransferAmount.setError("Số tiền chuyển phải lớn hơn 0");
            return;
        }
        if (amount > fromWallet.balance) {
            binding.tilTransferAmount.setError("Số dư ví nguồn không đủ");
            return;
        }
        if (!SupabaseConfig.isConfigured()) {
            Toast.makeText(this, R.string.m1_error_supabase_config, Toast.LENGTH_LONG).show();
            return;
        }

        String note = binding.edtTransferNote.getText() != null
                ? binding.edtTransferNote.getText().toString().trim() : "";

        setLoading(true);
        transferRepository.transfer(fromWallet.id, toWallet.id, amount, note, new ResultCallback<Void>() {
            @Override
            public void onSuccess(Void data) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);
                Toast.makeText(WalletTransferActivity.this, R.string.m1_transfer_success, Toast.LENGTH_SHORT).show();
                setResult(RESULT_OK);
                finish();
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);
                Toast.makeText(WalletTransferActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setLoading(boolean loading) {
        boolean canSubmit = !loading && wallets.size() >= 2;
        binding.btnConfirmTransfer.setEnabled(canSubmit);
        binding.tvTransferTopConfirm.setEnabled(canSubmit);
        binding.btnSwapWallets.setEnabled(!loading);
        binding.progressTransfer.setVisibility(loading ? View.VISIBLE : View.GONE);
    }
}
