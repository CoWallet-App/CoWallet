package com.ptuddd.cowallet.auth.register;

import android.content.Context;

import androidx.annotation.NonNull;

import com.ptuddd.cowallet.auth.AuthApi;
import com.ptuddd.cowallet.auth.AuthErrorParser;
import com.ptuddd.cowallet.core.model.AuthResponse;
import com.ptuddd.cowallet.core.model.UserProfile;
import com.ptuddd.cowallet.core.network.ApiClient;
import com.ptuddd.cowallet.core.network.ResultCallback;
import com.ptuddd.cowallet.core.session.SessionManager;
import com.ptuddd.cowallet.profile.ProfileApi;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RegisterRepository {

    public static class RegisterResult {
        public final boolean sessionActive;
        public final AuthResponse authResponse;

        public RegisterResult(boolean sessionActive, AuthResponse authResponse) {
            this.sessionActive = sessionActive;
            this.authResponse = authResponse;
        }
    }

    private final AuthApi authApi;
    private final ProfileApi profileApi;
    private final SessionManager sessionManager;

    public RegisterRepository(Context context) {
        this.authApi = ApiClient.getRetrofit(context).create(AuthApi.class);
        this.profileApi = ApiClient.getRetrofit(context).create(ProfileApi.class);
        this.sessionManager = SessionManager.getInstance(context);
    }

    public void signUp(String fullName, String email, String password, ResultCallback<RegisterResult> callback) {
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("full_name", fullName);

        Map<String, Object> body = new HashMap<>();
        body.put("email", email);
        body.put("password", password);
        body.put("data", metadata);

        authApi.signUp(body).enqueue(new Callback<AuthResponse>() {
            @Override
            public void onResponse(@NonNull Call<AuthResponse> call, @NonNull Response<AuthResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    AuthResponse auth = response.body();
                    boolean hasToken = auth.accessToken != null && !auth.accessToken.isEmpty() && auth.user != null;
                    if (hasToken) {
                        sessionManager.saveSession(
                                auth.accessToken,
                                auth.refreshToken,
                                auth.user.id,
                                auth.user.email,
                                fullName
                        );
                        upsertProfile(auth, fullName, callback);
                    } else if (auth.user != null && auth.user.isDuplicateUnconfirmedSignup()) {
                        callback.onError("Gmail này đã được đăng ký. Vui lòng đăng nhập hoặc chọn Quên mật khẩu.");
                    } else {
                        callback.onSuccess(new RegisterResult(false, auth));
                    }
                } else {
                    callback.onError(AuthErrorParser.parse(response, "Đăng ký thất bại"));
                }
            }

            @Override
            public void onFailure(@NonNull Call<AuthResponse> call, @NonNull Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Lỗi kết nối mạng");
            }
        });
    }

    private void upsertProfile(AuthResponse auth, String fullName, ResultCallback<RegisterResult> callback) {
        Map<String, Object> fields = new HashMap<>();
        fields.put("id", auth.user.id);
        fields.put("email", auth.user.email);
        fields.put("full_name", fullName);

        profileApi.upsertProfile("resolution=merge-duplicates,return=representation", fields)
                .enqueue(new Callback<List<UserProfile>>() {
                    @Override
                    public void onResponse(@NonNull Call<List<UserProfile>> call, @NonNull Response<List<UserProfile>> response) {
                        callback.onSuccess(new RegisterResult(true, auth));
                    }

                    @Override
                    public void onFailure(@NonNull Call<List<UserProfile>> call, @NonNull Throwable t) {
                        callback.onSuccess(new RegisterResult(true, auth));
                    }
                });
    }
}
