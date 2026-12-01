package com.ptuddd.cowallet.transaction;

import com.ptuddd.cowallet.core.model.Budget;
import com.ptuddd.cowallet.core.model.Category;
import com.ptuddd.cowallet.core.model.Transaction;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.Query;

/**
 * Retrofit API dùng cho cụm chức năng Thu–Chi, Danh mục & Ngân sách (TV2 phụ trách).
 */
public interface TransactionApi {

    @GET("rest/v1/transactions")
    Call<List<Transaction>> getTransactions(
            @Query("user_id") String userIdFilter,
            @Query("order") String order,
            @Query("limit") Integer limit
    );

    @POST("rest/v1/rpc/upsert_transaction_with_wallet")
    Call<Void> upsertTransactionWithWallet(@Body Map<String, Object> params);

    @GET("rest/v1/categories")
    Call<List<Category>> getCategories(@Query("order") String order);

    @POST("rest/v1/categories")
    Call<List<Category>> createCategory(
            @Header("Prefer") String prefer,
            @Body Category category
    );

    @GET("rest/v1/budgets")
    Call<List<Budget>> getBudgets(
            @Query("user_id") String userIdFilter,
            @Query("month_key") String monthFilter
    );
}
