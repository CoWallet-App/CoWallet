package com.ptuddd.cowallet.auth;

import com.ptuddd.cowallet.core.model.AuthResponse;

import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;

/**
 * Retrofit API dùng chung cho cụm chức năng auth (login, register, forgot_password).
 */
public interface AuthApi {

    @POST("auth/v1/token?grant_type=password")
    Call<AuthResponse> signIn(@Body Map<String, String> credentials);

    @POST("auth/v1/signup")
    Call<AuthResponse> signUp(@Body Map<String, Object> body);

    @POST("auth/v1/recover")
    Call<Void> resetPassword(@Body Map<String, String> body);
}
