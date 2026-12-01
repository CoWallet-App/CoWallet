package com.ptuddd.cowallet.auth.login;

import android.content.Context;

import androidx.annotation.NonNull;

import com.ptuddd.cowallet.auth.AuthApi;
import com.ptuddd.cowallet.core.model.AuthResponse;
import com.ptuddd.cowallet.core.network.ApiClient;
import com.ptuddd.cowallet.core.network.ResultCallback;
import com.ptuddd.cowallet.core.session.SessionManager;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Xử lý gọi API Đăng nhập Supabase và lưu phiên đăng nhập.
 */
public class LoginRepository {

    private final AuthApi api;
    private final SessionManager sessionManager;

    public LoginRepository(Context context) {
        this.api = ApiClient.getRetrofit(context).create(AuthApi.class);
        this.sessionManager = SessionManager.getInstance(context);
    }

    public void signIn(String email, String password, ResultCallback<AuthResponse> callback) {
        Map<String, String> body = new HashMap<>();
        body.put("email", email);
        body.put("password", password);

        api.signIn(body).enqueue(new Callback<AuthResponse>() {
            @Override
            public void onResponse(@NonNull Call<AuthResponse> call, @NonNull Response<AuthResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().user != null) {
                    AuthResponse auth = response.body();
                    sessionManager.saveSession(
                            auth.accessToken,
                            auth.refreshToken,
                            auth.user.id,
                            auth.user.email,
                            ""
                    );
                    callback.onSuccess(auth);
                } else {
                    callback.onError("Đăng nhập thất bại (HTTP " + response.code() + ")");
                }
            }

            @Override
            public void onFailure(@NonNull Call<AuthResponse> call, @NonNull Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Lỗi kết nối mạng");
            }
        });
    }
}
