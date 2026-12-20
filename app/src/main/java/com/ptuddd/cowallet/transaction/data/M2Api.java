package com.ptuddd.cowallet.transaction.data;

import com.google.gson.JsonElement;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Headers;
import retrofit2.http.POST;
import retrofit2.http.Query;

public interface M2Api {
    @GET("rest/v1/categories")
    Call<List<M2Category>> getCategories(
            @Query("select") String select,
            @Query("type") String typeFilter,
            @Query("order") String order
    );

    @Headers("Prefer: return=representation")
    @POST("rest/v1/categories")
    Call<List<M2Category>> createCategory(@Body Map<String, Object> body);

    @DELETE("rest/v1/categories")
    Call<Void> deleteCategory(@Query("id") String idFilter);

    @GET("rest/v1/wallets")
    Call<List<M2Wallet>> getWallets(
            @Query("select") String select,
            @Query("order") String order
    );

    @GET("rest/v1/transactions")
    Call<List<M2Transaction>> getTransactions(
            @Query("select") String select,
            @Query("and") String dateRangeFilter,
            @Query("type") String typeFilter,
            @Query("wallet_id") String walletFilter,
            @Query("category_id") String categoryFilter,
            @Query("note") String noteFilter,
            @Query("order") String order,
            @Query("limit") Integer limit
    );

    @GET("rest/v1/transactions")
    Call<List<M2Transaction>> getTransactionById(
            @Query("select") String select,
            @Query("id") String idFilter
    );

    @POST("rest/v1/rpc/upsert_transaction_with_wallet")
    Call<JsonElement> upsertTransaction(@Body Map<String, Object> body);

    @POST("rest/v1/rpc/delete_transaction_with_wallet")
    Call<JsonElement> deleteTransaction(@Body Map<String, Object> body);

    @POST("rest/v1/rpc/get_dashboard_summary")
    Call<M2DashboardSummary> getDashboardSummary(@Body Map<String, Object> body);
}
