package com.ptuddd.cowallet.group;

import com.ptuddd.cowallet.core.model.Group;
import com.ptuddd.cowallet.core.model.GroupExpense;
import com.ptuddd.cowallet.core.model.Settlement;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.Query;

/**
 * Retrofit API dùng cho cụm chức năng Quỹ Nhóm (list, invite_qr, expense, debt — TV3).
 */
public interface GroupApi {

    @GET("rest/v1/groups")
    Call<List<Group>> getGroups(@Query("order") String order);

    @POST("rest/v1/groups")
    Call<List<Group>> createGroup(
            @Header("Prefer") String prefer,
            @Body Group group
    );

    @GET("rest/v1/group_expenses")
    Call<List<GroupExpense>> getGroupExpenses(
            @Query("group_id") String groupIdFilter,
            @Query("order") String order
    );

    @GET("rest/v1/settlements")
    Call<List<Settlement>> getSettlements(
            @Query("group_id") String groupIdFilter,
            @Query("order") String order
    );

    @POST("rest/v1/rpc/settle_group_debt")
    Call<Void> settleGroupDebt(@Body Map<String, Object> params);
}
