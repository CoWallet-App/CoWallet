package com.ptuddd.cowallet.group;

import com.ptuddd.cowallet.core.model.Group;
import com.ptuddd.cowallet.core.model.GroupExpense;
import com.ptuddd.cowallet.core.model.GroupExpenseSplit;
import com.ptuddd.cowallet.core.model.GroupMember;
import com.ptuddd.cowallet.core.model.Settlement;
import com.ptuddd.cowallet.core.model.UserProfile;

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
 * Retrofit API dùng cho cụm chức năng Quỹ Nhóm (list, invite_qr, detail, expense, debt — TV3).
 */
public interface GroupApi {

    @GET("rest/v1/groups")
    Call<List<Group>> getGroups(@Query("order") String order);

    @POST("rest/v1/groups")
    Call<List<Group>> createGroup(
            @Header("Prefer") String prefer,
            @Body Map<String, Object> body
    );

    @PATCH("rest/v1/groups")
    Call<Void> updateGroup(
            @Query("id") String idFilter,
            @Body Map<String, Object> body
    );

    @POST("rest/v1/rpc/join_group_by_code")
    Call<Group> joinGroupByCode(@Body Map<String, Object> params);

    @GET("rest/v1/group_members")
    Call<List<GroupMember>> getGroupMembers(@Query("group_id") String groupIdFilter);

    @GET("rest/v1/profiles")
    Call<List<UserProfile>> getProfilesByIds(@Query("id") String idInFilter);

    @DELETE("rest/v1/group_members")
    Call<Void> leaveGroup(
            @Query("group_id") String groupIdFilter,
            @Query("user_id") String userIdFilter
    );

    @GET("rest/v1/group_expenses")
    Call<List<GroupExpense>> getGroupExpenses(
            @Query("group_id") String groupIdFilter,
            @Query("order") String order
    );

    @POST("rest/v1/group_expenses")
    Call<List<GroupExpense>> createGroupExpense(
            @Header("Prefer") String prefer,
            @Body Map<String, Object> body
    );

    @PATCH("rest/v1/group_expenses")
    Call<Void> updateGroupExpense(
            @Query("id") String idFilter,
            @Body Map<String, Object> body
    );

    @DELETE("rest/v1/group_expenses")
    Call<Void> deleteGroupExpense(@Query("id") String idFilter);

    @GET("rest/v1/group_expense_splits")
    Call<List<GroupExpenseSplit>> getGroupExpenseSplits(@Query("expense_id") String expenseIdInFilter);

    @POST("rest/v1/group_expense_splits")
    Call<Void> createGroupExpenseSplits(
            @Header("Prefer") String prefer,
            @Body List<Map<String, Object>> splits
    );

    @DELETE("rest/v1/group_expense_splits")
    Call<Void> deleteGroupExpenseSplits(@Query("expense_id") String expenseIdFilter);

    @GET("rest/v1/settlements")
    Call<List<Settlement>> getSettlements(
            @Query("group_id") String groupIdFilter,
            @Query("order") String order
    );

    @POST("rest/v1/rpc/settle_group_debt")
    Call<Void> settleGroupDebt(@Body Map<String, Object> params);

    @GET("rest/v1/wallets")
    Call<List<com.ptuddd.cowallet.core.model.Wallet>> getUserWallets(
            @Query("user_id") String userIdFilter,
            @Query("order") String order
    );

    @GET("rest/v1/transactions")
    Call<List<com.ptuddd.cowallet.core.model.Transaction>> getSyncedTransaction(
            @Query("user_id") String userIdFilter,
            @Query("group_expense_id") String groupExpenseIdFilter
    );

    @POST("rest/v1/rpc/upsert_transaction_with_wallet")
    Call<Void> upsertTransactionWithWallet(@Body Map<String, Object> params);

    @POST("rest/v1/rpc/delete_transaction_with_wallet")
    Call<Void> deleteTransactionWithWallet(@Body Map<String, Object> params);
}
