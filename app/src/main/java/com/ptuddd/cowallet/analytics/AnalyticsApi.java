package com.ptuddd.cowallet.analytics;

import com.ptuddd.cowallet.core.model.GroupExpense;
import com.ptuddd.cowallet.core.model.GroupMember;
import com.ptuddd.cowallet.core.model.Profile;
import com.ptuddd.cowallet.core.model.Transaction;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

/**
 * Retrofit API dùng cho cụm chức năng Báo cáo & Thống kê.
 */
public interface AnalyticsApi {

    // ==================== GIAO DỊCH CÁ NHÂN ====================

    @GET("rest/v1/transactions")
    Call<List<Transaction>> getTransactionsInRange(
            @Query("user_id") String userIdFilter,
            @Query("and") String dateRangeFilter,
            @Query("order") String order
    );

    // ==================== THÀNH VIÊN NHÓM ====================

    @GET("rest/v1/group_members")
    Call<List<GroupMember>> getMyGroupMembers(
            @Query("user_id") String userIdFilter
    );

    // ==================== CHI TIÊU NHÓM ====================

    @GET("rest/v1/group_expenses")
    Call<List<GroupExpense>> getGroupExpensesForStats(
            @Query("group_id") String groupIdFilter,
            @Query("order") String order
    );

    @GET("rest/v1/group_expenses")
    Call<List<GroupExpense>> getGroupExpensesForStatsInRange(
            @Query("group_id") String groupIdsFilter,
            @Query("and") String dateRangeFilter,
            @Query("order") String order
    );

    // ==================== HỒ SƠ THÀNH VIÊN ====================

    @GET("rest/v1/profiles")
    Call<List<Profile>> getProfilesByIds(
            @Query("id") String userIdsFilter,
            @Query("select") String columns
    );
}