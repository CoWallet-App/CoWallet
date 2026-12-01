package com.ptuddd.cowallet.wallet.manage;

import android.content.Context;

import androidx.annotation.NonNull;

import com.ptuddd.cowallet.core.model.Wallet;
import com.ptuddd.cowallet.core.network.ApiClient;
import com.ptuddd.cowallet.core.network.ResultCallback;
import com.ptuddd.cowallet.core.session.SessionManager;
import com.ptuddd.cowallet.wallet.WalletApi;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Quản lý dữ liệu danh sách Ví (wallet/manage/).
 */
public class WalletRepository {

    private final WalletApi api;
    private final SessionManager sessionManager;

    public WalletRepository(Context context) {
        this.api = ApiClient.getRetrofit(context).create(WalletApi.class);
        this.sessionManager = SessionManager.getInstance(context);
    }

    public void getMyWallets(ResultCallback<List<Wallet>> callback) {
        String userId = sessionManager.getUserId();
        api.getWallets("eq." + userId, "created_at.asc").enqueue(new Callback<List<Wallet>>() {
            @Override
            public void onResponse(@NonNull Call<List<Wallet>> call, @NonNull Response<List<Wallet>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    callback.onSuccess(response.body());
                } else {
                    callback.onError("Không tải được danh sách ví (HTTP " + response.code() + ")");
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Wallet>> call, @NonNull Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Lỗi kết nối mạng");
            }
        });
    }
}
