package com.ptuddd.cowallet.wallet.manage;

import android.content.Context;

import androidx.annotation.NonNull;

import com.ptuddd.cowallet.auth.AuthErrorParser;
import com.ptuddd.cowallet.core.model.Wallet;
import com.ptuddd.cowallet.core.network.ApiClient;
import com.ptuddd.cowallet.core.network.ResultCallback;
import com.ptuddd.cowallet.core.session.SessionManager;
import com.ptuddd.cowallet.wallet.WalletApi;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class WalletRepository {

    public static final String TYPE_CASH = "CASH";
    public static final String TYPE_BANK = "BANK";
    public static final String TYPE_EWALLET = "EWALLET";

    private final WalletApi api;
    private final SessionManager sessionManager;

    public WalletRepository(Context context) {
        this.api = ApiClient.getRetrofit(context).create(WalletApi.class);
        this.sessionManager = SessionManager.getInstance(context);
    }

    public void getMyWallets(ResultCallback<List<Wallet>> callback) {
        String userId = sessionManager.getUserId();
        if (userId == null || userId.isEmpty()) {
            callback.onError("Vui lòng đăng nhập để xem danh sách ví");
            return;
        }
        api.getWallets("eq." + userId, "created_at.asc").enqueue(new Callback<List<Wallet>>() {
            @Override
            public void onResponse(@NonNull Call<List<Wallet>> call, @NonNull Response<List<Wallet>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    callback.onSuccess(response.body());
                } else {
                    callback.onError(AuthErrorParser.parse(response, "Không tải được danh sách ví"));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Wallet>> call, @NonNull Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Lỗi kết nối mạng");
            }
        });
    }

    public void getTotalBalance(ResultCallback<Long> callback) {
        getMyWallets(new ResultCallback<List<Wallet>>() {
            @Override
            public void onSuccess(List<Wallet> wallets) {
                long total = 0L;
                for (Wallet wallet : wallets) {
                    total += wallet.balance;
                }
                callback.onSuccess(total);
            }

            @Override
            public void onError(String message) {
                callback.onError(message);
            }
        });
    }

    public void getWalletById(String walletId, ResultCallback<Wallet> callback) {
        api.getWalletById("eq." + walletId).enqueue(new Callback<List<Wallet>>() {
            @Override
            public void onResponse(@NonNull Call<List<Wallet>> call, @NonNull Response<List<Wallet>> response) {
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    callback.onSuccess(response.body().get(0));
                } else {
                    callback.onError(AuthErrorParser.parse(response, "Không tìm thấy ví"));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Wallet>> call, @NonNull Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Lỗi kết nối mạng");
            }
        });
    }

    public void createWallet(
            String name,
            String type,
            long balance,
            String icon,
            String colorHex,
            ResultCallback<Wallet> callback
    ) {
        String userId = sessionManager.getUserId();
        if (userId == null || userId.isEmpty()) {
            callback.onError("Vui lòng đăng nhập trước khi tạo ví");
            return;
        }

        Map<String, Object> fields = new HashMap<>();
        fields.put("user_id", userId);
        fields.put("name", name);
        fields.put("type", type);
        fields.put("balance", balance);
        fields.put("icon", icon);
        fields.put("color_hex", colorHex);

        api.createWallet("return=representation", fields).enqueue(new Callback<List<Wallet>>() {
            @Override
            public void onResponse(@NonNull Call<List<Wallet>> call, @NonNull Response<List<Wallet>> response) {
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    callback.onSuccess(response.body().get(0));
                } else {
                    callback.onError(AuthErrorParser.parse(response, "Không tạo được ví mới"));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Wallet>> call, @NonNull Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Lỗi kết nối mạng");
            }
        });
    }

    public void updateWallet(
            String walletId,
            String name,
            String type,
            long balance,
            String icon,
            String colorHex,
            ResultCallback<Wallet> callback
    ) {
        Map<String, Object> fields = new HashMap<>();
        fields.put("name", name);
        fields.put("type", type);
        fields.put("balance", balance);
        fields.put("icon", icon);
        fields.put("color_hex", colorHex);

        api.updateWallet("eq." + walletId, "return=representation", fields).enqueue(new Callback<List<Wallet>>() {
            @Override
            public void onResponse(@NonNull Call<List<Wallet>> call, @NonNull Response<List<Wallet>> response) {
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    callback.onSuccess(response.body().get(0));
                } else {
                    callback.onError(AuthErrorParser.parse(response, "Không cập nhật được ví"));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Wallet>> call, @NonNull Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Lỗi kết nối mạng");
            }
        });
    }

    public void updateWalletBalance(String walletId, long newBalance, ResultCallback<Wallet> callback) {
        Map<String, Object> fields = new HashMap<>();
        fields.put("balance", newBalance);

        api.updateWallet("eq." + walletId, "return=representation", fields).enqueue(new Callback<List<Wallet>>() {
            @Override
            public void onResponse(@NonNull Call<List<Wallet>> call, @NonNull Response<List<Wallet>> response) {
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    callback.onSuccess(response.body().get(0));
                } else {
                    callback.onError(AuthErrorParser.parse(response, "Không cập nhật được số dư ví"));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Wallet>> call, @NonNull Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Lỗi kết nối mạng");
            }
        });
    }

    public void deleteWallet(String walletId, ResultCallback<Void> callback) {
        api.deleteWallet("eq." + walletId).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if (response.isSuccessful()) {
                    callback.onSuccess(null);
                } else {
                    callback.onError(AuthErrorParser.parse(response, "Không xóa được ví"));
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Lỗi kết nối mạng");
            }
        });
    }

    public static String getTypeDisplayName(String type) {
        if (TYPE_BANK.equals(type)) {
            return "Ngân hàng";
        }
        if (TYPE_EWALLET.equals(type)) {
            return "Ví điện tử";
        }
        return "Tiền mặt";
    }
}
