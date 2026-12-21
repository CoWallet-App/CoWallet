package com.ptuddd.cowallet.analytics;

import com.ptuddd.cowallet.core.model.GroupExpense;
import com.ptuddd.cowallet.core.model.Transaction;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

/**
 * Retrofit API dùng cho cụm chức năng Báo cáo & Thống kê (TV4 phụ trách).
 */
public interface AnalyticsApi {

    @GET("rest/v1/transactions")
    Call<List<Transaction>> getTransactionsInRange(
            @Query("user_id") String userIdFilter,
            @Query("and") String dateRangeFilter,
            @Query("order") String order
    );

    @GET("rest/v1/group_expenses")
    Call<List<GroupExpense>> getGroupExpensesForStats(
            @Query("group_id") String groupIdFilter,
            @Query("order") String order
    );
}
