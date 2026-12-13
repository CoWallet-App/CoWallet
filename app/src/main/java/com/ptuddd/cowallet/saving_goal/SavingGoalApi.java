package com.ptuddd.cowallet.saving_goal;

import com.ptuddd.cowallet.core.model.SavingGoal;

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

public interface SavingGoalApi {

    @GET("rest/v1/saving_goals")
    Call<List<SavingGoal>> getSavingGoals(
            @Query("user_id") String userIdFilter,
            @Query("order") String order
    );

    @GET("rest/v1/saving_goals")
    Call<List<SavingGoal>> getSavingGoalById(@Query("id") String idFilter);

    @POST("rest/v1/saving_goals")
    Call<List<SavingGoal>> createSavingGoal(
            @Header("Prefer") String prefer,
            @Body Map<String, Object> fields
    );

    @PATCH("rest/v1/saving_goals")
    Call<List<SavingGoal>> updateSavingGoal(
            @Query("id") String idFilter,
            @Header("Prefer") String prefer,
            @Body Map<String, Object> fields
    );

    @DELETE("rest/v1/saving_goals")
    Call<Void> deleteSavingGoal(@Query("id") String idFilter);

    @POST("rest/v1/rpc/contribute_saving_goal")
    Call<Void> contributeSavingGoalRpc(@Body Map<String, Object> params);
}
