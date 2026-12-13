package com.ptuddd.cowallet.budget;

import com.ptuddd.cowallet.core.model.Budget;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Query;

/**
 * Retrofit API dùng cho cụm chức năng Ngân sách tháng (TV4 phụ trách).
 */
public interface BudgetApi {

    @GET("rest/v1/budgets")
    Call<List<Budget>> getBudgets(
            @Query("user_id") String userIdFilter,
            @Query("month_key") String monthFilter
    );

    @POST("rest/v1/budgets")
    Call<List<Budget>> createBudget(
            @Header("Prefer") String prefer,
            @Body Map<String, Object> fields
    );

    @PATCH("rest/v1/budgets")
    Call<List<Budget>> updateBudget(
            @Query("id") String idFilter,
            @Header("Prefer") String prefer,
            @Body Map<String, Object> fields
    );

    @DELETE("rest/v1/budgets")
    Call<Void> deleteBudget(@Query("id") String idFilter);
}
