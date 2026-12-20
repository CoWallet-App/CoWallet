package com.ptuddd.cowallet.transaction.data;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.JsonElement;
import com.ptuddd.cowallet.core.network.ApiClient;

import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class TransactionRepository {
    private static final String TX_SELECT = "*,categories(name,color,icon),wallets(name)";
    private static final String TX_ORDER = "transaction_date.desc,created_at.desc";

    private final M2Api api;

    public interface DataCallback<T> {
        void onSuccess(T data);
        void onError(String message);
    }

    public TransactionRepository(Context context) {
        this.api = ApiClient.getRetrofit(context.getApplicationContext()).create(M2Api.class);
    }

    public void getDashboardSummary(Date start, Date end, DataCallback<M2DashboardSummary> callback) {
        Map<String, Object> body = new HashMap<>();
        body.put("p_start", M2FormatUtils.toIsoUtc(start));
        body.put("p_end", M2FormatUtils.toIsoUtc(end));

        api.getDashboardSummary(body).enqueue(new Callback<M2DashboardSummary>() {
            @Override
            public void onResponse(@NonNull Call<M2DashboardSummary> call, @NonNull Response<M2DashboardSummary> response) {
                if (response.isSuccessful() && response.body() != null) {
                    callback.onSuccess(response.body());
                } else {
                    callback.onError("Lỗi tải tổng quan (" + response.code() + ")");
                }
            }

            @Override
            public void onFailure(@NonNull Call<M2DashboardSummary> call, @NonNull Throwable t) {
                callback.onError("Lỗi kết nối: " + t.getMessage());
            }
        });
    }

    public void getTransactions(
            @Nullable Date start,
            @Nullable Date end,
            @Nullable String type,
            @Nullable String walletId,
            @Nullable String categoryId,
            @Nullable String searchNote,
            @Nullable Integer limit,
            DataCallback<List<M2Transaction>> callback
    ) {
        String dateFilter = null;
        if (start != null && end != null) {
            dateFilter = "(transaction_date.gte." + M2FormatUtils.toIsoUtc(start)
                    + ",transaction_date.lte." + M2FormatUtils.toIsoUtc(end) + ")";
        }
        String typeFilter = (type != null && !type.isEmpty()) ? "eq." + type : null;
        String walletFilter = (walletId != null && !walletId.isEmpty()) ? "eq." + walletId : null;
        String categoryFilter = (categoryId != null && !categoryId.isEmpty()) ? "eq." + categoryId : null;
        String noteFilter = null;
        if (searchNote != null && !searchNote.trim().isEmpty()) {
            String sanitized = searchNote.trim().replace("*", "").replace(",", " ");
            noteFilter = "ilike.*" + sanitized + "*";
        }

        api.getTransactions(TX_SELECT, dateFilter, typeFilter, walletFilter, categoryFilter, noteFilter, TX_ORDER, limit)
                .enqueue(new Callback<List<M2Transaction>>() {
                    @Override
                    public void onResponse(@NonNull Call<List<M2Transaction>> call, @NonNull Response<List<M2Transaction>> response) {
                        if (response.isSuccessful()) {
                            callback.onSuccess(response.body() != null ? response.body() : Collections.emptyList());
                        } else {
                            callback.onError("Lỗi tải giao dịch (" + response.code() + ")");
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<List<M2Transaction>> call, @NonNull Throwable t) {
                        callback.onError("Lỗi kết nối: " + t.getMessage());
                    }
                });
    }

    public void getTransactionById(String id, DataCallback<M2Transaction> callback) {
        api.getTransactionById(TX_SELECT, "eq." + id).enqueue(new Callback<List<M2Transaction>>() {
            @Override
            public void onResponse(@NonNull Call<List<M2Transaction>> call, @NonNull Response<List<M2Transaction>> response) {
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    callback.onSuccess(response.body().get(0));
                } else {
                    callback.onError("Không tìm thấy giao dịch");
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<M2Transaction>> call, @NonNull Throwable t) {
                callback.onError("Lỗi kết nối: " + t.getMessage());
            }
        });
    }

    public void upsertTransaction(
            @Nullable String id,
            String walletId,
            @Nullable String categoryId,
            String type,
            double amount,
            String note,
            Date transactionDate,
            DataCallback<Void> callback
    ) {
        Map<String, Object> body = new HashMap<>();
        if (id != null && !id.isEmpty()) {
            body.put("p_id", id);
        }
        body.put("p_wallet_id", walletId);
        if (categoryId != null && !categoryId.isEmpty()) {
            body.put("p_category_id", categoryId);
        }
        body.put("p_type", type);
        body.put("p_amount", amount);
        body.put("p_note", note != null ? note.trim() : "");
        body.put("p_transaction_date", M2FormatUtils.toIsoUtc(transactionDate));

        api.upsertTransaction(body).enqueue(new Callback<JsonElement>() {
            @Override
            public void onResponse(@NonNull Call<JsonElement> call, @NonNull Response<JsonElement> response) {
                if (response.isSuccessful()) {
                    callback.onSuccess(null);
                } else {
                    callback.onError("Lưu giao dịch thất bại (" + response.code() + ")");
                }
            }

            @Override
            public void onFailure(@NonNull Call<JsonElement> call, @NonNull Throwable t) {
                callback.onError("Lỗi kết nối: " + t.getMessage());
            }
        });
    }

    public void deleteTransaction(String id, DataCallback<Void> callback) {
        Map<String, Object> body = new HashMap<>();
        body.put("p_id", id);

        api.deleteTransaction(body).enqueue(new Callback<JsonElement>() {
            @Override
            public void onResponse(@NonNull Call<JsonElement> call, @NonNull Response<JsonElement> response) {
                if (response.isSuccessful()) {
                    callback.onSuccess(null);
                } else {
                    callback.onError("Xóa giao dịch thất bại (" + response.code() + ")");
                }
            }

            @Override
            public void onFailure(@NonNull Call<JsonElement> call, @NonNull Throwable t) {
                callback.onError("Lỗi kết nối: " + t.getMessage());
            }
        });
    }

    public void getWallets(DataCallback<List<M2Wallet>> callback) {
        api.getWallets("id,name,balance", "name.asc").enqueue(new Callback<List<M2Wallet>>() {
            @Override
            public void onResponse(@NonNull Call<List<M2Wallet>> call, @NonNull Response<List<M2Wallet>> response) {
                if (response.isSuccessful()) {
                    callback.onSuccess(response.body() != null ? response.body() : Collections.emptyList());
                } else {
                    callback.onError("Lỗi tải ví (" + response.code() + ")");
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<M2Wallet>> call, @NonNull Throwable t) {
                callback.onError("Lỗi kết nối: " + t.getMessage());
            }
        });
    }

    public void getCategories(@Nullable String type, DataCallback<List<M2Category>> callback) {
        String typeFilter = (type != null && !type.isEmpty()) ? "eq." + type : null;
        api.getCategories("*", typeFilter, "is_default.desc,name.asc").enqueue(new Callback<List<M2Category>>() {
            @Override
            public void onResponse(@NonNull Call<List<M2Category>> call, @NonNull Response<List<M2Category>> response) {
                if (response.isSuccessful()) {
                    callback.onSuccess(response.body() != null ? response.body() : Collections.emptyList());
                } else {
                    callback.onError("Lỗi tải danh mục (" + response.code() + ")");
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<M2Category>> call, @NonNull Throwable t) {
                callback.onError("Lỗi kết nối: " + t.getMessage());
            }
        });
    }

    public void createCategory(String userId, String name, String type, String color, DataCallback<Void> callback) {
        Map<String, Object> body = new HashMap<>();
        body.put("user_id", userId);
        body.put("name", name.trim());
        body.put("type", type);
        body.put("color", color);
        body.put("icon", "custom");
        body.put("is_default", false);

        api.createCategory(body).enqueue(new Callback<List<M2Category>>() {
            @Override
            public void onResponse(@NonNull Call<List<M2Category>> call, @NonNull Response<List<M2Category>> response) {
                if (response.isSuccessful()) {
                    callback.onSuccess(null);
                } else {
                    callback.onError("Thêm danh mục thất bại (" + response.code() + ")");
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<M2Category>> call, @NonNull Throwable t) {
                callback.onError("Lỗi kết nối: " + t.getMessage());
            }
        });
    }

    public void deleteCategory(String id, DataCallback<Void> callback) {
        api.deleteCategory("eq." + id).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if (response.isSuccessful()) {
                    callback.onSuccess(null);
                } else if (response.code() == 409) {
                    callback.onError("Không thể xóa danh mục đang có giao dịch");
                } else {
                    callback.onError("Xóa danh mục thất bại (" + response.code() + ")");
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                callback.onError("Lỗi kết nối: " + t.getMessage());
            }
        });
    }
}
