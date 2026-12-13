package com.ptuddd.cowallet.wallet;

import com.ptuddd.cowallet.core.model.SavingGoal;
import com.ptuddd.cowallet.core.model.Wallet;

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

public interface WalletApi {

    @GET("rest/v1/wallets")
    Call<List<Wallet>> getWallets(
            @Query("user_id") String userIdFilter,
            @Query("order") String order
    );

    @GET("rest/v1/wallets")
    Call<List<Wallet>> getWalletById(@Query("id") String idFilter);

    @POST("rest/v1/wallets")
    Call<List<Wallet>> createWallet(
            @Header("Prefer") String prefer,
            @Body Map<String, Object> fields
    );

    @PATCH("rest/v1/wallets")
    Call<List<Wallet>> updateWallet(
            @Query("id") String idFilter,
            @Header("Prefer") String prefer,
            @Body Map<String, Object> fields
    );

    @DELETE("rest/v1/wallets")
    Call<Void> deleteWallet(@Query("id") String idFilter);

    @POST("rest/v1/rpc/transfer_wallet")
    Call<Void> transferBetweenWallets(@Body Map<String, Object> params);

    @GET("rest/v1/saving_goals")
    Call<List<SavingGoal>> getSavingGoals(@Query("user_id") String userIdFilter);
}
