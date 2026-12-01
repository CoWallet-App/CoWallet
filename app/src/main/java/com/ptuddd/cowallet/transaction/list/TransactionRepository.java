package com.ptuddd.cowallet.transaction.list;

import android.content.Context;

import androidx.annotation.NonNull;

import com.ptuddd.cowallet.core.model.Transaction;
import com.ptuddd.cowallet.core.network.ApiClient;
import com.ptuddd.cowallet.core.network.ResultCallback;
import com.ptuddd.cowallet.core.session.SessionManager;
import com.ptuddd.cowallet.transaction.TransactionApi;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Tải & lọc danh sách giao dịch Thu–Chi (transaction/list/).
 */
public class TransactionRepository {

    private final TransactionApi api;
    private final SessionManager sessionManager;

    public TransactionRepository(Context context) {
        this.api = ApiClient.getRetrofit(context).create(TransactionApi.class);
        this.sessionManager = SessionManager.getInstance(context);
    }

    public void getRecentTransactions(int limit, ResultCallback<List<Transaction>> callback) {
        String userId = sessionManager.getUserId();
        api.getTransactions("eq." + userId, "transaction_date.desc", limit)
                .enqueue(new Callback<List<Transaction>>() {
                    @Override
                    public void onResponse(@NonNull Call<List<Transaction>> call, @NonNull Response<List<Transaction>> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            callback.onSuccess(response.body());
                        } else {
                            callback.onError("Không tải được giao dịch (HTTP " + response.code() + ")");
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<List<Transaction>> call, @NonNull Throwable t) {
                        callback.onError(t.getMessage() != null ? t.getMessage() : "Lỗi kết nối mạng");
                    }
                });
    }
}
