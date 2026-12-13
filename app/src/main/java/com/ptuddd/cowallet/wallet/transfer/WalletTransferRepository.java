package com.ptuddd.cowallet.wallet.transfer;

import android.content.Context;

import androidx.annotation.NonNull;

import com.ptuddd.cowallet.auth.AuthErrorParser;
import com.ptuddd.cowallet.core.network.ApiClient;
import com.ptuddd.cowallet.core.network.ResultCallback;
import com.ptuddd.cowallet.wallet.WalletApi;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class WalletTransferRepository {

    private final WalletApi api;

    public WalletTransferRepository(Context context) {
        this.api = ApiClient.getRetrofit(context).create(WalletApi.class);
    }

    public void transfer(
            String fromWalletId,
            String toWalletId,
            long amount,
            String note,
            ResultCallback<Void> callback
    ) {
        Map<String, Object> params = new HashMap<>();
        params.put("p_from_wallet_id", fromWalletId);
        params.put("p_to_wallet_id", toWalletId);
        params.put("p_amount", amount);
        params.put("p_note", note != null ? note : "");

        api.transferBetweenWallets(params).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if (response.isSuccessful()) {
                    callback.onSuccess(null);
                } else {
                    callback.onError(AuthErrorParser.parse(response, "Chuyển tiền giữa ví thất bại"));
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Lỗi kết nối mạng");
            }
        });
    }
}
