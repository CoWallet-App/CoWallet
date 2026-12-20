package com.ptuddd.cowallet.analytics;

import com.ptuddd.cowallet.core.model.Budget;
import com.ptuddd.cowallet.core.model.Category;
import com.ptuddd.cowallet.core.model.Transaction;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface AnalyticsApi {

    @GET("rest/v1/transactions")
    Call<List<Transaction>> getTransactionsInRange(
            @Query("user_id") String userIdFilter,
            @Query("and") String dateRangeFilter,
            @Query("order") String order
    );

    @GET("rest/v1/categories")
    Call<List<Category>> getCategories(
            @Query("or") String userFilter
    );

    @GET("rest/v1/budgets")
    Call<List<Budget>> getBudgets(
            @Query("user_id") String userIdFilter,
            @Query("order") String order
    );
}
