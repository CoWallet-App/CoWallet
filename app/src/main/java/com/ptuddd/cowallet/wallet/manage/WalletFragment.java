package com.ptuddd.cowallet.wallet.manage;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.ptuddd.cowallet.R;
import com.ptuddd.cowallet.auth.login.LoginActivity;
import com.ptuddd.cowallet.core.config.SupabaseConfig;
import com.ptuddd.cowallet.core.model.SavingGoal;
import com.ptuddd.cowallet.core.model.Wallet;
import com.ptuddd.cowallet.core.network.ResultCallback;
import com.ptuddd.cowallet.core.session.SessionManager;
import com.ptuddd.cowallet.core.utils.CurrencyUtils;
import com.ptuddd.cowallet.core.utils.NavConstants;
import com.ptuddd.cowallet.databinding.FragmentWalletManageBinding;
import com.ptuddd.cowallet.saving_goal.ContributeGoalDialog;
import com.ptuddd.cowallet.saving_goal.SavingGoalAdapter;
import com.ptuddd.cowallet.saving_goal.SavingGoalFormActivity;
import com.ptuddd.cowallet.saving_goal.SavingGoalRepository;
import com.ptuddd.cowallet.wallet.transfer.WalletTransferActivity;

import java.util.ArrayList;
import java.util.List;

/**
 * Tab Ví tiền & Mục tiêu tiết kiệm (Module 1).
 */
public class WalletFragment extends Fragment {

    private FragmentWalletManageBinding binding;
    private SessionManager sessionManager;
    private WalletRepository walletRepository;
    private SavingGoalRepository savingGoalRepository;
    private WalletAdapter walletAdapter;
    private SavingGoalAdapter savingGoalAdapter;
    private final List<Wallet> cachedWallets = new ArrayList<>();
    private int pendingRequests = 0;
    private boolean wasLoggedIn = false;

    private final ActivityResultLauncher<Intent> formLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK) {
                    refreshWalletData();
                }
            });

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentWalletManageBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Context context = requireContext();
        sessionManager = SessionManager.getInstance(context);
        walletRepository = new WalletRepository(context);
        savingGoalRepository = new SavingGoalRepository(context);
        wasLoggedIn = sessionManager.isLoggedIn();

        setupRecyclerViews();
        setupListeners();
        renderSessionState();
        refreshWalletData();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (binding == null) {
            return;
        }
        boolean loggedIn = sessionManager.isLoggedIn();
        renderSessionState();
        if (loggedIn && !wasLoggedIn) {
            refreshWalletData();
        }
        wasLoggedIn = loggedIn;
    }

    private void setupRecyclerViews() {
        walletAdapter = new WalletAdapter(wallet -> {
            Intent intent = new Intent(requireContext(), WalletFormActivity.class);
            intent.putExtra(NavConstants.EXTRA_WALLET_ID, wallet.id);
            formLauncher.launch(intent);
        });
        binding.rvM1Wallets.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvM1Wallets.setAdapter(walletAdapter);

        savingGoalAdapter = new SavingGoalAdapter(new SavingGoalAdapter.OnSavingGoalActionListener() {
            @Override
            public void onGoalClick(SavingGoal goal) {
                Intent intent = new Intent(requireContext(), SavingGoalFormActivity.class);
                intent.putExtra(SavingGoalFormActivity.EXTRA_SAVING_GOAL_ID, goal.id);
                formLauncher.launch(intent);
            }

            @Override
            public void onContributeClick(SavingGoal goal) {
                if (!requireAuthenticated()) {
                    return;
                }
                ContributeGoalDialog.show(requireContext(), goal, cachedWallets, WalletFragment.this::handleContribute);
            }
        });
        binding.rvM1SavingGoals.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvM1SavingGoals.setAdapter(savingGoalAdapter);
    }

    private void setupListeners() {
        binding.swipeRefreshM1Wallet.setOnRefreshListener(this::refreshWalletData);

        binding.btnM1AddWallet.setOnClickListener(v -> {
            if (requireAuthenticated()) {
                formLauncher.launch(new Intent(requireContext(), WalletFormActivity.class));
            }
        });

        binding.btnM1TransferWallet.setOnClickListener(v -> {
            if (requireAuthenticated()) {
                formLauncher.launch(new Intent(requireContext(), WalletTransferActivity.class));
            }
        });

        binding.btnM1AddGoal.setOnClickListener(v -> {
            if (requireAuthenticated()) {
                formLauncher.launch(new Intent(requireContext(), SavingGoalFormActivity.class));
            }
        });
    }

    private void renderSessionState() {
        if (!sessionManager.isLoggedIn()) {
            binding.tvM1TotalBalance.setText(CurrencyUtils.formatVnd(0L));
            cachedWallets.clear();
            walletAdapter.submitList(cachedWallets);
            savingGoalAdapter.submitList(new ArrayList<>());
            binding.tvM1EmptyWallets.setVisibility(View.VISIBLE);
            binding.tvM1EmptyGoals.setVisibility(View.VISIBLE);
        }
    }

    private void refreshWalletData() {
        if (binding == null) {
            return;
        }
        if (!sessionManager.isLoggedIn() || !SupabaseConfig.isConfigured()) {
            binding.swipeRefreshM1Wallet.setRefreshing(false);
            renderSessionState();
            return;
        }

        binding.swipeRefreshM1Wallet.setRefreshing(true);
        pendingRequests = 2;

        walletRepository.getMyWallets(new ResultCallback<List<Wallet>>() {
            @Override
            public void onSuccess(List<Wallet> wallets) {
                if (isAdded() && binding != null) {
                    bindWallets(wallets);
                }
                completeOneRequest();
            }

            @Override
            public void onError(String message) {
                if (isAdded()) {
                    Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                }
                completeOneRequest();
            }
        });

        savingGoalRepository.getMySavingGoals(new ResultCallback<List<SavingGoal>>() {
            @Override
            public void onSuccess(List<SavingGoal> goals) {
                if (isAdded() && binding != null) {
                    bindSavingGoals(goals);
                }
                completeOneRequest();
            }

            @Override
            public void onError(String message) {
                if (isAdded()) {
                    Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                }
                completeOneRequest();
            }
        });
    }

    private void completeOneRequest() {
        pendingRequests = Math.max(0, pendingRequests - 1);
        if (pendingRequests == 0 && binding != null) {
            binding.swipeRefreshM1Wallet.setRefreshing(false);
        }
    }

    private void bindWallets(List<Wallet> wallets) {
        cachedWallets.clear();
        if (wallets != null) {
            cachedWallets.addAll(wallets);
        }

        long total = 0L;
        for (Wallet wallet : cachedWallets) {
            total += wallet.balance;
        }
        binding.tvM1TotalBalance.setText(CurrencyUtils.formatVnd(total));
        walletAdapter.submitList(cachedWallets);
        binding.tvM1EmptyWallets.setVisibility(cachedWallets.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void bindSavingGoals(List<SavingGoal> goals) {
        savingGoalAdapter.submitList(goals);
        boolean empty = goals == null || goals.isEmpty();
        binding.tvM1EmptyGoals.setVisibility(empty ? View.VISIBLE : View.GONE);
    }

    private void handleContribute(SavingGoal goal, Wallet sourceWallet, long amount) {
        binding.swipeRefreshM1Wallet.setRefreshing(true);
        savingGoalRepository.contributeFromWallet(goal, sourceWallet, amount, new ResultCallback<Void>() {
            @Override
            public void onSuccess(Void data) {
                if (isAdded()) {
                    Toast.makeText(requireContext(), R.string.m1_contribute_success, Toast.LENGTH_SHORT).show();
                    refreshWalletData();
                }
            }

            @Override
            public void onError(String message) {
                if (isAdded() && binding != null) {
                    binding.swipeRefreshM1Wallet.setRefreshing(false);
                    Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                }
            }
        });
    }

    private boolean requireAuthenticated() {
        if (!sessionManager.isLoggedIn()) {
            Toast.makeText(requireContext(), R.string.m1_error_not_logged_in, Toast.LENGTH_SHORT).show();
            startActivity(new Intent(requireContext(), LoginActivity.class));
            return false;
        }
        return true;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
