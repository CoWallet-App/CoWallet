package com.ptuddd.cowallet.wallet.transfer;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.ptuddd.cowallet.R;
import com.ptuddd.cowallet.auth.AuthValidator;
import com.ptuddd.cowallet.core.config.SupabaseConfig;
import com.ptuddd.cowallet.core.model.Wallet;
import com.ptuddd.cowallet.core.network.ResultCallback;
import com.ptuddd.cowallet.core.utils.CurrencyUtils;
import com.ptuddd.cowallet.databinding.ActivityWalletTransferBinding;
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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityWalletTransferBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        walletRepository = new WalletRepository(this);
        transferRepository = new WalletTransferRepository(this);

        setupListeners();
        loadWallets();
    }

    private void setupListeners() {
        binding.btnTransferBack.setOnClickListener(v -> finish());
        binding.btnSwapWallets.setOnClickListener(v -> swapWallets());
        binding.btnConfirmTransfer.setOnClickListener(v -> handleTransfer());

        binding.chipQuick100k.setOnClickListener(v -> binding.edtTransferAmount.setText("100000"));
        binding.chipQuick500k.setOnClickListener(v -> binding.edtTransferAmount.setText("500000"));
        binding.chipQuick1m.setOnClickListener(v -> binding.edtTransferAmount.setText("1000000"));
        binding.chipQuickAll.setOnClickListener(v -> {
            if (fromIndex >= 0 && fromIndex < wallets.size()) {
                long available = Math.max(0L, wallets.get(fromIndex).balance);
                binding.edtTransferAmount.setText(String.valueOf(available));
            }
        });
    }

    private void loadWallets() {
        setLoading(true);
        walletRepository.getMyWallets(new ResultCallback<List<Wallet>>() {
            @Override
            public void onSuccess(List<Wallet> data) {
                setLoading(false);
                wallets.clear();
                wallets.addAll(data);
                bindWalletDropdowns();
            }

            @Override
            public void onError(String message) {
                setLoading(false);
                Toast.makeText(WalletTransferActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void bindWalletDropdowns() {
        if (wallets.size() < 2) {
            binding.btnConfirmTransfer.setEnabled(false);
            Toast.makeText(this, R.string.m1_transfer_need_two_wallets, Toast.LENGTH_LONG).show();
            return;
        }

        List<String> labels = new ArrayList<>();
        for (Wallet wallet : wallets) {
            labels.add(wallet.name + " (" + CurrencyUtils.formatVnd(wallet.balance) + ")");
        }

        ArrayAdapter<String> fromAdapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, labels);
        ArrayAdapter<String> toAdapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, labels);

        binding.actvFromWallet.setAdapter(fromAdapter);
        binding.actvToWallet.setAdapter(toAdapter);

        binding.actvFromWallet.setOnItemClickListener((parent, view, position, id) -> {
            fromIndex = position;
            updateBalanceLabels();
        });
        binding.actvToWallet.setOnItemClickListener((parent, view, position, id) -> {
            toIndex = position;
            updateBalanceLabels();
        });

        fromIndex = 0;
        toIndex = 1;
        applySelectionTexts();
    }

    private void swapWallets() {
        if (wallets.size() < 2 || fromIndex < 0 || toIndex < 0) {
            return;
        }
        int temp = fromIndex;
        fromIndex = toIndex;
        toIndex = temp;
        applySelectionTexts();
    }

    private void applySelectionTexts() {
        if (fromIndex >= 0 && fromIndex < wallets.size()) {
            Wallet from = wallets.get(fromIndex);
            binding.actvFromWallet.setText(from.name, false);
        }
        if (toIndex >= 0 && toIndex < wallets.size()) {
            Wallet to = wallets.get(toIndex);
            binding.actvToWallet.setText(to.name, false);
        }
        updateBalanceLabels();
    }

    private void updateBalanceLabels() {
        if (fromIndex >= 0 && fromIndex < wallets.size()) {
            binding.tvFromWalletBalance.setText("Số dư khả dụng: " + CurrencyUtils.formatVnd(wallets.get(fromIndex).balance));
        }
        if (toIndex >= 0 && toIndex < wallets.size()) {
            binding.tvToWalletBalance.setText("Số dư hiện tại: " + CurrencyUtils.formatVnd(wallets.get(toIndex).balance));
        }
    }

    private void handleTransfer() {
        binding.tilFromWallet.setError(null);
        binding.tilToWallet.setError(null);
        binding.tilTransferAmount.setError(null);

        if (wallets.size() < 2 || fromIndex < 0 || toIndex < 0) {
            Toast.makeText(this, R.string.m1_transfer_need_two_wallets, Toast.LENGTH_SHORT).show();
            return;
        }

        Wallet fromWallet = wallets.get(fromIndex);
        Wallet toWallet = wallets.get(toIndex);

        if (fromWallet.id.equals(toWallet.id)) {
            binding.tilToWallet.setError("Ví đích phải khác ví nguồn");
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
                setLoading(false);
                Toast.makeText(WalletTransferActivity.this, R.string.m1_transfer_success, Toast.LENGTH_SHORT).show();
                setResult(RESULT_OK);
                finish();
            }

            @Override
            public void onError(String message) {
                setLoading(false);
                Toast.makeText(WalletTransferActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setLoading(boolean loading) {
        binding.btnConfirmTransfer.setEnabled(!loading && wallets.size() >= 2);
        binding.btnSwapWallets.setEnabled(!loading);
        binding.progressTransfer.setVisibility(loading ? View.VISIBLE : View.GONE);
    }
}
