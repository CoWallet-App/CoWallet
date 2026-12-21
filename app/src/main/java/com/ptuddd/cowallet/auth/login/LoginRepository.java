package com.ptuddd.cowallet.auth.login;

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

public class LoginRepository {

    private final AuthApi authApi;
    private final ProfileApi profileApi;
    private final SessionManager sessionManager;

    public LoginRepository(Context context) {
        this.authApi = ApiClient.getRetrofit(context).create(AuthApi.class);
        this.profileApi = ApiClient.getRetrofit(context).create(ProfileApi.class);
        this.sessionManager = SessionManager.getInstance(context);
    }

    public void signIn(String email, String password, ResultCallback<AuthResponse> callback) {
        Map<String, String> body = new HashMap<>();
        body.put("email", email);
        body.put("password", password);

        authApi.signIn(body).enqueue(new Callback<AuthResponse>() {
            @Override
            public void onResponse(@NonNull Call<AuthResponse> call, @NonNull Response<AuthResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().user != null) {
                    AuthResponse auth = response.body();
                    sessionManager.saveSession(
                            auth.accessToken,
                            auth.refreshToken,
                            auth.user.id,
                            auth.user.email,
                            auth.user.getMetadataFullName()
                    );
                    syncProfileName(auth, callback);
                } else {
                    callback.onError(AuthErrorParser.parse(response, "Đăng nhập thất bại"));
                }
            }

            @Override
            public void onFailure(@NonNull Call<AuthResponse> call, @NonNull Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Lỗi kết nối mạng");
            }
        });
    }

    public interface SessionRefreshCallback {
        void onSuccess(AuthResponse data);

        void onSessionExpired(String message);

        void onNetworkError(String message);
    }

    public void refreshSession(ResultCallback<AuthResponse> callback) {
        refreshSessionWithStatus(new SessionRefreshCallback() {
            @Override
            public void onSuccess(AuthResponse data) {
                callback.onSuccess(data);
            }

            @Override
            public void onSessionExpired(String message) {
                callback.onError(message);
            }

            @Override
            public void onNetworkError(String message) {
                callback.onError(message);
            }
        });
    }

    public void refreshSessionWithStatus(SessionRefreshCallback callback) {
        String refreshToken = sessionManager.getRefreshToken();
        if (refreshToken == null || refreshToken.isEmpty()) {
            callback.onSessionExpired("Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại");
            return;
        }

        Map<String, String> body = new HashMap<>();
        body.put("refresh_token", refreshToken);

        authApi.refreshToken(body).enqueue(new Callback<AuthResponse>() {
            @Override
            public void onResponse(@NonNull Call<AuthResponse> call, @NonNull Response<AuthResponse> response) {
                if (response.isSuccessful()
                        && response.body() != null
                        && response.body().accessToken != null
                        && !response.body().accessToken.isEmpty()) {
                    AuthResponse auth = response.body();
                    String nextRefresh = (auth.refreshToken != null && !auth.refreshToken.isEmpty())
                            ? auth.refreshToken
                            : refreshToken;
                    String userId = (auth.user != null && auth.user.id != null && !auth.user.id.isEmpty())
                            ? auth.user.id
                            : sessionManager.getUserId();
                    String email = (auth.user != null && auth.user.email != null && !auth.user.email.isEmpty())
                            ? auth.user.email
                            : sessionManager.getUserEmail();
                    sessionManager.saveSession(
                            auth.accessToken,
                            nextRefresh,
                            userId,
                            email,
                            sessionManager.getUserName()
                    );
                    callback.onSuccess(auth);
                    return;
                }

                String latestRefresh = sessionManager.getRefreshToken();
                if (sessionManager.isLoggedIn()
                        && latestRefresh != null
                        && !latestRefresh.isEmpty()
                        && !latestRefresh.equals(refreshToken)) {
                    callback.onSuccess(null);
                    return;
                }

                int code = response.code();
                String message = AuthErrorParser.parse(response, "Không làm mới được phiên đăng nhập");
                if (code == 400 || code == 401 || code == 403) {
                    callback.onSessionExpired(message);
                } else {
                    callback.onNetworkError(message);
                }
            }

            @Override
            public void onFailure(@NonNull Call<AuthResponse> call, @NonNull Throwable t) {
                callback.onNetworkError(t.getMessage() != null ? t.getMessage() : "Lỗi kết nối mạng");
            }
        });
    }

    public void signOut(ResultCallback<Void> callback) {
        authApi.signOut().enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                sessionManager.clearSession();
                callback.onSuccess(null);
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                sessionManager.clearSession();
                callback.onSuccess(null);
            }
        });
    }

    private void syncProfileName(AuthResponse auth, ResultCallback<AuthResponse> callback) {
        profileApi.getProfile("eq." + auth.user.id).enqueue(new Callback<List<UserProfile>>() {
            @Override
            public void onResponse(@NonNull Call<List<UserProfile>> call, @NonNull Response<List<UserProfile>> response) {
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    UserProfile profile = response.body().get(0);
                    String fullName = profile.fullName != null ? profile.fullName : "";
                    sessionManager.saveSession(
                            auth.accessToken,
                            auth.refreshToken,
                            auth.user.id,
                            auth.user.email,
                            fullName
                    );
                }
                callback.onSuccess(auth);
            }

            @Override
            public void onFailure(@NonNull Call<List<UserProfile>> call, @NonNull Throwable t) {
                callback.onSuccess(auth);
            }
        });
    }
}
