package com.ptuddd.cowallet.analytics;

import com.ptuddd.cowallet.core.model.Budget;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Headers;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Query;

public interface BudgetApi {

    // Lấy ngân sách của người dùng
    @GET("rest/v1/budgets")
    Call<List<Budget>> getBudgets(
            @Query("user_id") String userIdFilter,
            @Query("month_key") String monthFilter,
            @Query("order") String order
    );

    // Thêm ngân sách
    @POST("rest/v1/budgets")
    @Headers("Prefer: return=representation")
    Call<List<Budget>> createBudget(
            @Body Map<String, Object> body
    );

    // Cập nhật ngân sách
    @PATCH("rest/v1/budgets")
    @Headers("Prefer: return=representation")
    Call<List<Budget>> updateBudget(
            @Query("id") String idFilter,
            @Query("user_id") String userIdFilter,
            @Body Map<String, Object> body
    );

    // Xóa ngân sách
    @DELETE("rest/v1/budgets")
    Call<Void> deleteBudget(
            @Query("id") String idFilter,
            @Query("user_id") String userIdFilter
    );
}