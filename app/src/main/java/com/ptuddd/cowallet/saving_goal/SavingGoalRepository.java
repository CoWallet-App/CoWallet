package com.ptuddd.cowallet.saving_goal;

import android.content.Context;

import androidx.annotation.NonNull;

import com.ptuddd.cowallet.auth.AuthErrorParser;
import com.ptuddd.cowallet.core.model.SavingGoal;
import com.ptuddd.cowallet.core.model.Wallet;
import com.ptuddd.cowallet.core.network.ApiClient;
import com.ptuddd.cowallet.core.network.ResultCallback;
import com.ptuddd.cowallet.core.session.SessionManager;
import com.ptuddd.cowallet.wallet.manage.WalletRepository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SavingGoalRepository {

    private final SavingGoalApi api;
    private final WalletRepository walletRepository;
    private final SessionManager sessionManager;

    public SavingGoalRepository(Context context) {
        this.api = ApiClient.getRetrofit(context).create(SavingGoalApi.class);
        this.walletRepository = new WalletRepository(context);
        this.sessionManager = SessionManager.getInstance(context);
    }

    public void getMySavingGoals(ResultCallback<List<SavingGoal>> callback) {
        String userId = sessionManager.getUserId();
        if (userId == null || userId.isEmpty()) {
            callback.onError("Vui lòng đăng nhập để xem mục tiêu tiết kiệm");
            return;
        }
        api.getSavingGoals("eq." + userId, "created_at.desc").enqueue(new Callback<List<SavingGoal>>() {
            @Override
            public void onResponse(@NonNull Call<List<SavingGoal>> call, @NonNull Response<List<SavingGoal>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    callback.onSuccess(response.body());
                } else {
                    callback.onError(AuthErrorParser.parse(response, "Không tải được mục tiêu tiết kiệm"));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<SavingGoal>> call, @NonNull Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Lỗi kết nối mạng");
            }
        });
    }

    public void getSavingGoalById(String goalId, ResultCallback<SavingGoal> callback) {
        api.getSavingGoalById("eq." + goalId).enqueue(new Callback<List<SavingGoal>>() {
            @Override
            public void onResponse(@NonNull Call<List<SavingGoal>> call, @NonNull Response<List<SavingGoal>> response) {
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    callback.onSuccess(response.body().get(0));
                } else {
                    callback.onError(AuthErrorParser.parse(response, "Không tìm thấy mục tiêu tiết kiệm"));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<SavingGoal>> call, @NonNull Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Lỗi kết nối mạng");
            }
        });
    }

    public void createSavingGoal(
            String name,
            long targetAmount,
            long currentAmount,
            String deadline,
            ResultCallback<SavingGoal> callback
    ) {
        String userId = sessionManager.getUserId();
        if (userId == null || userId.isEmpty()) {
            callback.onError("Vui lòng đăng nhập trước khi tạo mục tiêu");
            return;
        }

        Map<String, Object> fields = new HashMap<>();
        fields.put("user_id", userId);
        fields.put("name", name);
        fields.put("target_amount", targetAmount);
        fields.put("current_amount", currentAmount);
        if (deadline != null && !deadline.isEmpty()) {
            fields.put("deadline", deadline);
        }

        api.createSavingGoal("return=representation", fields).enqueue(new Callback<List<SavingGoal>>() {
            @Override
            public void onResponse(@NonNull Call<List<SavingGoal>> call, @NonNull Response<List<SavingGoal>> response) {
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    callback.onSuccess(response.body().get(0));
                } else {
                    callback.onError(AuthErrorParser.parse(response, "Không tạo được mục tiêu tiết kiệm"));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<SavingGoal>> call, @NonNull Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Lỗi kết nối mạng");
            }
        });
    }

    public void updateSavingGoal(
            String goalId,
            String name,
            long targetAmount,
            long currentAmount,
            String deadline,
            ResultCallback<SavingGoal> callback
    ) {
        Map<String, Object> fields = new HashMap<>();
        fields.put("name", name);
        fields.put("target_amount", targetAmount);
        fields.put("current_amount", currentAmount);
        fields.put("deadline", (deadline != null && !deadline.isEmpty()) ? deadline : null);

        api.updateSavingGoal("eq." + goalId, "return=representation", fields).enqueue(new Callback<List<SavingGoal>>() {
            @Override
            public void onResponse(@NonNull Call<List<SavingGoal>> call, @NonNull Response<List<SavingGoal>> response) {
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    callback.onSuccess(response.body().get(0));
                } else {
                    callback.onError(AuthErrorParser.parse(response, "Không cập nhật được mục tiêu"));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<SavingGoal>> call, @NonNull Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Lỗi kết nối mạng");
            }
        });
    }

    public void deleteSavingGoal(String goalId, ResultCallback<Void> callback) {
        api.deleteSavingGoal("eq." + goalId).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if (response.isSuccessful()) {
                    callback.onSuccess(null);
                } else {
                    callback.onError(AuthErrorParser.parse(response, "Không xóa được mục tiêu"));
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Lỗi kết nối mạng");
            }
        });
    }

    public void contributeFromWallet(
            SavingGoal goal,
            Wallet sourceWallet,
            long amount,
            ResultCallback<Void> callback
    ) {
        Map<String, Object> params = new HashMap<>();
        params.put("p_goal_id", goal.id);
        params.put("p_wallet_id", sourceWallet.id);
        params.put("p_amount", amount);

        api.contributeSavingGoalRpc(params).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if (response.isSuccessful()) {
                    callback.onSuccess(null);
                } else if (response.code() == 404) {
                    contributeFallback(goal, sourceWallet, amount, callback);
                } else {
                    callback.onError(AuthErrorParser.parse(response, "Nạp tiền vào mục tiêu thất bại"));
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Lỗi kết nối mạng");
            }
        });
    }

    private void contributeFallback(
            SavingGoal goal,
            Wallet sourceWallet,
            long amount,
            ResultCallback<Void> callback
    ) {
        long oldBalance = sourceWallet.balance;
        long updatedWalletBalance = oldBalance - amount;
        long updatedGoalAmount = goal.currentAmount + amount;

        walletRepository.updateWalletBalance(sourceWallet.id, updatedWalletBalance, new ResultCallback<Wallet>() {
            @Override
            public void onSuccess(Wallet data) {
                Map<String, Object> fields = new HashMap<>();
                fields.put("current_amount", updatedGoalAmount);

                api.updateSavingGoal("eq." + goal.id, "return=representation", fields)
                        .enqueue(new Callback<List<SavingGoal>>() {
                            @Override
                            public void onResponse(@NonNull Call<List<SavingGoal>> call, @NonNull Response<List<SavingGoal>> response) {
                                if (response.isSuccessful()) {
                                    callback.onSuccess(null);
                                } else {
                                    rollbackWallet(sourceWallet.id, oldBalance);
                                    callback.onError(AuthErrorParser.parse(response, "Không cập nhật được số tiền mục tiêu"));
                                }
                            }

                            @Override
                            public void onFailure(@NonNull Call<List<SavingGoal>> call, @NonNull Throwable t) {
                                rollbackWallet(sourceWallet.id, oldBalance);
                                callback.onError(t.getMessage() != null ? t.getMessage() : "Lỗi kết nối mạng");
                            }
                        });
            }

            @Override
            public void onError(String message) {
                callback.onError(message);
            }
        });
    }

    private void rollbackWallet(String walletId, long originalBalance) {
        walletRepository.updateWalletBalance(walletId, originalBalance, new ResultCallback<Wallet>() {
            @Override
            public void onSuccess(Wallet data) {
            }

            @Override
            public void onError(String message) {
            }
        });
    }
}
