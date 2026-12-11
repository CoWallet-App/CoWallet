package com.ptuddd.cowallet.auth.forgot_password;

import android.content.Context;

import androidx.annotation.NonNull;

import com.ptuddd.cowallet.auth.AuthApi;
import com.ptuddd.cowallet.auth.AuthErrorParser;
import com.ptuddd.cowallet.core.model.AuthResponse;
import com.ptuddd.cowallet.core.network.ApiClient;
import com.ptuddd.cowallet.core.network.ResultCallback;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ForgotPasswordRepository {

    private final AuthApi authApi;

    public ForgotPasswordRepository(Context context) {
        this.authApi = ApiClient.getRetrofit(context).create(AuthApi.class);
    }

    public void sendResetEmail(String email, ResultCallback<Void> callback) {
        Map<String, String> body = new HashMap<>();
        body.put("email", email);

        authApi.resetPassword(body).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if (response.isSuccessful()) {
                    callback.onSuccess(null);
                } else {
                    callback.onError(AuthErrorParser.parse(response, "Không gửi được mã khôi phục"));
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Lỗi kết nối mạng");
            }
        });
    }

    public void verifyRecoveryOtp(String email, String otpCode, ResultCallback<AuthResponse> callback) {
        Map<String, String> body = new HashMap<>();
        body.put("email", email);
        body.put("token", otpCode);
        body.put("type", "recovery");

        authApi.verifyOtp(body).enqueue(new Callback<AuthResponse>() {
            @Override
            public void onResponse(@NonNull Call<AuthResponse> call, @NonNull Response<AuthResponse> response) {
                if (response.isSuccessful()
                        && response.body() != null
                        && response.body().accessToken != null
                        && !response.body().accessToken.isEmpty()) {
                    callback.onSuccess(response.body());
                } else {
                    callback.onError(AuthErrorParser.parse(response, "Mã xác nhận không đúng hoặc đã hết hạn"));
                }
            }

            @Override
            public void onFailure(@NonNull Call<AuthResponse> call, @NonNull Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Lỗi kết nối mạng");
            }
        });
    }

    public void updatePasswordWithRecoveryToken(
            String recoveryAccessToken,
            String newPassword,
            ResultCallback<Void> callback
    ) {
        if (recoveryAccessToken == null || recoveryAccessToken.trim().isEmpty()) {
            callback.onError("Phiên khôi phục không hợp lệ, vui lòng thử lại");
            return;
        }
        Map<String, String> body = new HashMap<>();
        body.put("password", newPassword);

        authApi.updatePasswordWithToken("Bearer " + recoveryAccessToken.trim(), body).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if (response.isSuccessful()) {
                    callback.onSuccess(null);
                } else {
                    callback.onError(AuthErrorParser.parse(response, "Không đặt lại được mật khẩu mới"));
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Lỗi kết nối mạng");
            }
        });
    }
}
