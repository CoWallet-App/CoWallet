package com.ptuddd.cowallet.auth.change_password;

import android.content.Context;

import androidx.annotation.NonNull;

import com.ptuddd.cowallet.auth.AuthApi;
import com.ptuddd.cowallet.auth.AuthErrorParser;
import com.ptuddd.cowallet.core.model.AuthResponse;
import com.ptuddd.cowallet.core.network.ApiClient;
import com.ptuddd.cowallet.core.network.ResultCallback;
import com.ptuddd.cowallet.core.session.SessionManager;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ChangePasswordRepository {

    private final AuthApi authApi;
    private final SessionManager sessionManager;

    public ChangePasswordRepository(Context context) {
        this.authApi = ApiClient.getRetrofit(context).create(AuthApi.class);
        this.sessionManager = SessionManager.getInstance(context);
    }

    /**
     * Xác thực mật khẩu hiện tại trước khi cập nhật mật khẩu mới.
     */
    public void verifyAndUpdatePassword(
            String email,
            String currentPassword,
            String newPassword,
            ResultCallback<Void> callback
    ) {
        if (email == null || email.trim().isEmpty()) {
            updatePassword(newPassword, callback);
            return;
        }

        Map<String, String> creds = new HashMap<>();
        creds.put("email", email.trim());
        creds.put("password", currentPassword);

        authApi.signIn(creds).enqueue(new Callback<AuthResponse>() {
            @Override
            public void onResponse(@NonNull Call<AuthResponse> call, @NonNull Response<AuthResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().accessToken != null) {
                    AuthResponse auth = response.body();
                    String userId = auth.user != null && auth.user.id != null
                            ? auth.user.id
                            : sessionManager.getUserId();
                    String userEmail = auth.user != null && auth.user.email != null
                            ? auth.user.email
                            : email.trim();
                    sessionManager.saveSession(
                            auth.accessToken,
                            auth.refreshToken != null ? auth.refreshToken : "",
                            userId,
                            userEmail,
                            sessionManager.getUserName()
                    );
                    updatePassword(newPassword, callback);
                } else {
                    callback.onError("Mật khẩu hiện tại không chính xác");
                }
            }

            @Override
            public void onFailure(@NonNull Call<AuthResponse> call, @NonNull Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Lỗi kết nối mạng");
            }
        });
    }

    public void updatePassword(String newPassword, ResultCallback<Void> callback) {
        Map<String, String> body = new HashMap<>();
        body.put("password", newPassword);

        authApi.updatePassword(body).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if (response.isSuccessful()) {
                    callback.onSuccess(null);
                } else {
                    callback.onError(AuthErrorParser.parse(response, "Đổi mật khẩu thất bại"));
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Lỗi kết nối mạng");
            }
        });
    }
}
