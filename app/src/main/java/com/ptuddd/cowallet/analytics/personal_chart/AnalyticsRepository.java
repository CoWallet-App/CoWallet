
package com.ptuddd.cowallet.analytics.personal_chart;

import android.content.Context;

import com.ptuddd.cowallet.analytics.AnalyticsApi;
import com.ptuddd.cowallet.core.model.Budget;
import com.ptuddd.cowallet.core.model.Category;
import com.ptuddd.cowallet.core.model.Transaction;
import com.ptuddd.cowallet.core.network.ApiClient;
import com.ptuddd.cowallet.core.network.ResultCallback;
import com.ptuddd.cowallet.core.session.SessionManager;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AnalyticsRepository {

    private final AnalyticsApi api;
    private final SessionManager sessionManager;

    public AnalyticsRepository(Context context) {
        api = ApiClient.getRetrofit(context)
                .create(AnalyticsApi.class);

        sessionManager = SessionManager.getInstance(context);
    }

    private String getUserId() {
        return sessionManager.getUserId();
    }

    public void getTransactionsByRange(
            String fromIso,
            String toIso,
            ResultCallback<List<Transaction>> callback
    ) {
        String userId = getUserId();

        if (userId == null || userId.trim().isEmpty()) {
            callback.onError("Không tìm thấy người dùng. Vui lòng đăng nhập lại.");
            return;
        }

        String rangeExpr =
                "(transaction_date.gte." + fromIso
                        + ",transaction_date.lte." + toIso + ")";

        api.getTransactionsInRange(
                "eq." + userId,
                rangeExpr,
                "transaction_date.asc"
        ).enqueue(new Callback<List<Transaction>>() {

            @Override
            public void onResponse(
                    Call<List<Transaction>> call,
                    Response<List<Transaction>> response
            ) {
                if (response.isSuccessful() && response.body() != null) {
                    callback.onSuccess(response.body());
                } else {
                    callback.onError(
                            "Không thể tải giao dịch. HTTP "
                                    + response.code()
                    );
                }
            }

            @Override
            public void onFailure(
                    Call<List<Transaction>> call,
                    Throwable t
            ) {
                callback.onError("Lỗi kết nối: " + t.getMessage());
            }
        });
    }

    public void getCategories(
            ResultCallback<List<Category>> callback
    ) {
        String userId = getUserId();

        if (userId == null || userId.trim().isEmpty()) {
            callback.onError("Không tìm thấy người dùng.");
            return;
        }

        String userFilter =
                "(user_id.is.null,user_id.eq." + userId + ")";

        api.getCategories(userFilter)
                .enqueue(new Callback<List<Category>>() {

                    @Override
                    public void onResponse(
                            Call<List<Category>> call,
                            Response<List<Category>> response
                    ) {
                        if (response.isSuccessful() && response.body() != null) {
                            callback.onSuccess(response.body());
                        } else {
                            callback.onError(
                                    "Không thể tải danh mục. HTTP "
                                            + response.code()
                            );
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<List<Category>> call,
                            Throwable t
                    ) {
                        callback.onError("Lỗi kết nối: " + t.getMessage());
                    }
                });
    }

    public void getBudgets(
            ResultCallback<List<Budget>> callback
    ) {
        String userId = getUserId();

        if (userId == null || userId.trim().isEmpty()) {
            callback.onError("Không tìm thấy người dùng.");
            return;
        }

        api.getBudgets(
                "eq." + userId,
                "month_key.desc"
        ).enqueue(new Callback<List<Budget>>() {

            @Override
            public void onResponse(
                    Call<List<Budget>> call,
                    Response<List<Budget>> response
            ) {
                if (response.isSuccessful() && response.body() != null) {
                    callback.onSuccess(response.body());
                } else {
                    callback.onError(
                            "Không thể tải ngân sách. HTTP "
                                    + response.code()
                    );
                }
            }

            @Override
            public void onFailure(
                    Call<List<Budget>> call,
                    Throwable t
            ) {
                callback.onError("Lỗi kết nối: " + t.getMessage());
            }
        });
    }
}
