package com.ptuddd.cowallet.wallet;

import com.ptuddd.cowallet.core.model.SavingGoal;
import com.ptuddd.cowallet.core.model.Wallet;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.Query;

/**
 * Retrofit API cho chức năng Quản lý Ví, Chuyển tiền ví & Mục tiêu tiết kiệm.
 */
public interface WalletApi {

    @GET("rest/v1/wallets")
    Call<List<Wallet>> getWallets(
            @Query("user_id") String userIdFilter,
            @Query("order") String order
    );

    @POST("rest/v1/wallets")
    Call<List<Wallet>> createWallet(
            @Header("Prefer") String prefer,
            @Body Wallet wallet
    );

    @POST("rest/v1/rpc/transfer_wallet")
    Call<Void> transferBetweenWallets(@Body Map<String, Object> params);

    @GET("rest/v1/saving_goals")
    Call<List<SavingGoal>> getSavingGoals(@Query("user_id") String userIdFilter);
}
