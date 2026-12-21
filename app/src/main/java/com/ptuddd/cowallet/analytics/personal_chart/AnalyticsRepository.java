package com.ptuddd.cowallet.analytics.personal_chart;

import android.content.Context;

import androidx.annotation.NonNull;

import com.ptuddd.cowallet.analytics.AnalyticsApi;
import com.ptuddd.cowallet.core.model.Transaction;
import com.ptuddd.cowallet.core.network.ApiClient;
import com.ptuddd.cowallet.core.network.ResultCallback;
import com.ptuddd.cowallet.core.session.SessionManager;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Lấy dữ liệu phục vụ biểu đồ Thu–Chi cá nhân (analytics/personal_chart/).
 */
public class AnalyticsRepository {

    private final AnalyticsApi api;
    private final SessionManager sessionManager;

    public AnalyticsRepository(Context context) {
        this.api = ApiClient.getRetrofit(context).create(AnalyticsApi.class);
        this.sessionManager = SessionManager.getInstance(context);
    }

    public void getTransactionsByRange(String fromIso, String toIso, ResultCallback<List<Transaction>> callback) {
        String userId = sessionManager.getUserId();
        String rangeExpr = "(transaction_date.gte." + fromIso + ",transaction_date.lte." + toIso + ")";
        api.getTransactionsInRange("eq." + userId, rangeExpr, "transaction_date.asc")
                .enqueue(new Callback<List<Transaction>>() {
                    @Override
                    public void onResponse(@NonNull Call<List<Transaction>> call, @NonNull Response<List<Transaction>> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            callback.onSuccess(response.body());
                        } else {
                            callback.onError("Không tải được dữ liệu báo cáo (HTTP " + response.code() + ")");
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<List<Transaction>> call, @NonNull Throwable t) {
                        callback.onError(t.getMessage() != null ? t.getMessage() : "Lỗi kết nối mạng");
                    }
                });
    }
}
