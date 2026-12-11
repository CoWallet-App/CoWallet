package com.ptuddd.cowallet.auth;

import com.ptuddd.cowallet.core.model.AuthResponse;

import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.PUT;

public interface AuthApi {

    @POST("auth/v1/token?grant_type=password")
    Call<AuthResponse> signIn(@Body Map<String, String> credentials);

    @POST("auth/v1/token?grant_type=refresh_token")
    Call<AuthResponse> refreshToken(@Body Map<String, String> body);

    @POST("auth/v1/token?grant_type=pkce")
    Call<AuthResponse> exchangePkceCode(@Body Map<String, String> body);

    @POST("auth/v1/signup")
    Call<AuthResponse> signUp(@Body Map<String, Object> body);

    @POST("auth/v1/verify")
    Call<AuthResponse> verifyOtp(@Body Map<String, String> body);

    @POST("auth/v1/resend")
    Call<Void> resendOtp(@Body Map<String, String> body);

    @GET("auth/v1/user")
    Call<AuthResponse.AuthUser> getCurrentUser(@Header("Authorization") String authorization);

    @POST("auth/v1/recover")
    Call<Void> resetPassword(@Body Map<String, String> body);

    @PUT("auth/v1/user")
    Call<Void> updatePassword(@Body Map<String, String> body);

    @PUT("auth/v1/user")
    Call<Void> updatePasswordWithToken(
            @Header("Authorization") String authorization,
            @Body Map<String, String> body
    );

    @POST("auth/v1/logout")
    Call<Void> signOut();
}
