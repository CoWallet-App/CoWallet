package com.ptuddd.cowallet.wallet.manage;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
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
import java.util.Locale;

public class WalletFragment extends Fragment {

    private FragmentWalletManageBinding binding;
    private SessionManager sessionManager;
    private WalletRepository walletRepository;
    private SavingGoalRepository savingGoalRepository;
    private WalletAdapter walletAdapter;
    private SavingGoalAdapter savingGoalAdapter;
    private final List<Wallet> cachedWallets = new ArrayList<>();
    private final List<SavingGoal> cachedGoals = new ArrayList<>();
    private String searchQuery = "";
    private int pendingRequests = 0;
    private boolean skipNextResumeRefresh = false;

    private final ActivityResultLauncher<Intent> formLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK) {
                    skipNextResumeRefresh = true;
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
        skipNextResumeRefresh = true;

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
        renderSessionState();
        if (skipNextResumeRefresh) {
            skipNextResumeRefresh = false;
            return;
        }
        if (sessionManager.isLoggedIn()) {
            refreshWalletData();
        }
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
                intent.putExtra(NavConstants.EXTRA_SAVING_GOAL_ID, goal.id);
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

        binding.btnM1SearchWallet.setOnClickListener(v -> toggleSearchBar());
        binding.btnM1ClearSearch.setOnClickListener(v -> {
            binding.edtM1SearchWallet.setText("");
            hideSearchBar();
        });
        binding.edtM1SearchWallet.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                searchQuery = s != null ? s.toString().trim() : "";
                applyFilteredLists();
            }
        });

        binding.btnM1WalletNotify.setOnClickListener(v -> showSavingGoalReminders());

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

        View.OnClickListener addGoalListener = v -> {
            if (requireAuthenticated()) {
                formLauncher.launch(new Intent(requireContext(), SavingGoalFormActivity.class));
            }
        };
        binding.btnM1AddGoal.setOnClickListener(addGoalListener);
        binding.tvM1GoldBadge.setOnClickListener(addGoalListener);
    }

    private void toggleSearchBar() {
        if (binding.llM1SearchContainer.getVisibility() == View.VISIBLE) {
            binding.edtM1SearchWallet.setText("");
            hideSearchBar();
        } else {
            binding.llM1SearchContainer.setVisibility(View.VISIBLE);
            binding.edtM1SearchWallet.requestFocus();
            InputMethodManager imm = (InputMethodManager) requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.showSoftInput(binding.edtM1SearchWallet, InputMethodManager.SHOW_IMPLICIT);
            }
        }
    }

    private void hideSearchBar() {
        binding.llM1SearchContainer.setVisibility(View.GONE);
        searchQuery = "";
        applyFilteredLists();
        InputMethodManager imm = (InputMethodManager) requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null && binding.edtM1SearchWallet.getWindowToken() != null) {
            imm.hideSoftInputFromWindow(binding.edtM1SearchWallet.getWindowToken(), 0);
        }
    }

    private void showSavingGoalReminders() {
        if (cachedGoals.isEmpty()) {
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.m1_notification_title)
                    .setMessage(R.string.m1_notification_empty)
                    .setPositiveButton(android.R.string.ok, null)
                    .show();
            return;
        }

        StringBuilder summary = new StringBuilder();
        for (int i = 0; i < cachedGoals.size(); i++) {
            SavingGoal goal = cachedGoals.get(i);
            int percent = goal.getProgressPercent();
            long remaining = Math.max(0L, goal.targetAmount - goal.currentAmount);
            if (i > 0) {
                summary.append("\n\n");
            }
            summary.append("• ").append(goal.name).append(" (").append(percent).append("%)");
            if (remaining <= 0L) {
                summary.append("\n   Đã hoàn thành mục tiêu!");
            } else {
                summary.append("\n   Còn thiếu: ").append(CurrencyUtils.formatVnd(remaining));
            }
        }

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.m1_notification_title)
                .setMessage(summary.toString())
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private void renderSessionState() {
        if (!sessionManager.isLoggedIn()) {
            cachedWallets.clear();
            cachedGoals.clear();
            updateAssetHeroSummary();
            applyFilteredLists();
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
        updateAssetHeroSummary();
        applyFilteredLists();
    }

    private void bindSavingGoals(List<SavingGoal> goals) {
        cachedGoals.clear();
        if (goals != null) {
            cachedGoals.addAll(goals);
        }
        int completedCount = 0;
        for (SavingGoal g : cachedGoals) {
            if (g.getProgressPercent() >= 100) {
                completedCount++;
            }
        }
        if (cachedGoals.isEmpty()) {
            binding.tvM1GoldBadge.setText(R.string.m1_gold_badge_label);
        } else {
            binding.tvM1GoldBadge.setText(completedCount + "/" + cachedGoals.size() + " hoàn thành");
        }
        updateAssetHeroSummary();
        applyFilteredLists();
    }

    private void updateAssetHeroSummary() {
        if (binding == null || !isAdded()) {
            return;
        }
        long walletTotal = 0L;
        for (Wallet wallet : cachedWallets) {
            walletTotal += wallet.balance;
        }
        long savingTotal = 0L;
        for (SavingGoal goal : cachedGoals) {
            savingTotal += Math.max(0L, goal.currentAmount);
        }
        long totalAssets = walletTotal + savingTotal;
        binding.tvM1TotalBalance.setText(CurrencyUtils.formatVnd(totalAssets));
        binding.tvM1AssetBreakdown.setText(getString(
                R.string.m1_asset_breakdown,
                CurrencyUtils.formatVnd(walletTotal),
                CurrencyUtils.formatVnd(savingTotal)
        ));
    }

    private void applyFilteredLists() {
        if (binding == null) {
            return;
        }
        String queryLower = searchQuery.toLowerCase(Locale.ROOT);

        List<Wallet> filteredWallets = new ArrayList<>();
        for (Wallet w : cachedWallets) {
            if (queryLower.isEmpty()
                    || (w.name != null && w.name.toLowerCase(Locale.ROOT).contains(queryLower))
                    || WalletRepository.getTypeDisplayName(w.type).toLowerCase(Locale.ROOT).contains(queryLower)) {
                filteredWallets.add(w);
            }
        }
        walletAdapter.submitList(filteredWallets);
        binding.tvM1EmptyWallets.setText(queryLower.isEmpty() ? R.string.m1_empty_wallets : R.string.m1_search_empty);
        binding.tvM1EmptyWallets.setVisibility(filteredWallets.isEmpty() ? View.VISIBLE : View.GONE);

        List<SavingGoal> filteredGoals = new ArrayList<>();
        for (SavingGoal g : cachedGoals) {
            if (queryLower.isEmpty()
                    || (g.name != null && g.name.toLowerCase(Locale.ROOT).contains(queryLower))) {
                filteredGoals.add(g);
            }
        }
        savingGoalAdapter.submitList(filteredGoals);
        binding.tvM1EmptyGoals.setText(queryLower.isEmpty() ? R.string.m1_empty_saving_goals : R.string.m1_search_empty);
        binding.tvM1EmptyGoals.setVisibility(filteredGoals.isEmpty() ? View.VISIBLE : View.GONE);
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
