package com.ptuddd.cowallet.analytics;

import com.ptuddd.cowallet.core.model.Group;
import com.ptuddd.cowallet.core.model.GroupExpense;
import com.ptuddd.cowallet.core.model.GroupMember;
import com.ptuddd.cowallet.core.model.Transaction;
import com.ptuddd.cowallet.core.model.UserProfile;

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

    @GET("rest/v1/group_members")
    Call<List<GroupMember>> getMyGroupMembers(
            @Query("user_id") String userIdFilter
    );

    @GET("rest/v1/groups")
    Call<List<Group>> getGroupsByIds(
            @Query("id") String groupIdsFilter,
            @Query("order") String order
    );

    @GET("rest/v1/group_expenses")
    Call<List<GroupExpense>> getGroupExpensesForStatsInRange(
            @Query("group_id") String groupIdsFilter,
            @Query("and") String dateRangeFilter,
            @Query("order") String order
    );

    @GET("rest/v1/profiles")
    Call<List<UserProfile>> getProfilesByIds(
            @Query("id") String userIdsFilter,
            @Query("select") String columns
    );
}
