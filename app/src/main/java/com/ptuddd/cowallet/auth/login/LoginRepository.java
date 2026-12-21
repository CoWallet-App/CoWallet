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

    public void completeGooglePkceLogin(String authCode, String codeVerifier, ResultCallback<AuthResponse> callback) {
        if (authCode == null || authCode.isEmpty() || codeVerifier == null || codeVerifier.isEmpty()) {
            callback.onError("Phiên xác thực Google không hợp lệ, vui lòng thử lại");
            return;
        }
        Map<String, String> body = new HashMap<>();
        body.put("auth_code", authCode);
        body.put("code_verifier", codeVerifier);

        authApi.exchangePkceCode(body).enqueue(new Callback<AuthResponse>() {
            @Override
            public void onResponse(@NonNull Call<AuthResponse> call, @NonNull Response<AuthResponse> response) {
                if (response.isSuccessful()
                        && response.body() != null
                        && response.body().accessToken != null
                        && !response.body().accessToken.isEmpty()
                        && response.body().user != null) {
                    handleAuthenticatedOAuthSession(response.body(), callback);
                } else {
                    callback.onError(AuthErrorParser.parse(response, "Đăng nhập Google thất bại"));
                }
            }

            @Override
            public void onFailure(@NonNull Call<AuthResponse> call, @NonNull Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Lỗi kết nối mạng");
            }
        });
    }

    public void completeGoogleImplicitLogin(String accessToken, String refreshToken, ResultCallback<AuthResponse> callback) {
        if (accessToken == null || accessToken.isEmpty()) {
            callback.onError("Không nhận được token từ Google");
            return;
        }

        authApi.getCurrentUser("Bearer " + accessToken).enqueue(new Callback<AuthResponse.AuthUser>() {
            @Override
            public void onResponse(@NonNull Call<AuthResponse.AuthUser> call, @NonNull Response<AuthResponse.AuthUser> response) {
                if (response.isSuccessful() && response.body() != null && response.body().id != null) {
                    AuthResponse auth = new AuthResponse();
                    auth.accessToken = accessToken;
                    auth.refreshToken = refreshToken != null ? refreshToken : "";
                    auth.user = response.body();
                    handleAuthenticatedOAuthSession(auth, callback);
                } else {
                    callback.onError(AuthErrorParser.parse(response, "Không lấy được thông tin tài khoản Google"));
                }
            }

            @Override
            public void onFailure(@NonNull Call<AuthResponse.AuthUser> call, @NonNull Throwable t) {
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

                // Nếu TokenAuthenticator vừa xoay vòng refresh_token trong lúc request này đang chạy,
                // phiên hiện tại vẫn hợp lệ nên không được đá user ra màn hình đăng nhập.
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

    private void handleAuthenticatedOAuthSession(AuthResponse auth, ResultCallback<AuthResponse> callback) {
        String fallbackName = resolveDisplayName(auth.user);
        sessionManager.saveSession(
                auth.accessToken,
                auth.refreshToken,
                auth.user.id,
                auth.user.email,
                fallbackName
        );
        syncOrCreateOAuthProfile(auth, fallbackName, callback);
    }

    private void syncOrCreateOAuthProfile(AuthResponse auth, String fallbackName, ResultCallback<AuthResponse> callback) {
        profileApi.getProfile("eq." + auth.user.id).enqueue(new Callback<List<UserProfile>>() {
            @Override
            public void onResponse(@NonNull Call<List<UserProfile>> call, @NonNull Response<List<UserProfile>> response) {
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    UserProfile existing = response.body().get(0);
                    String name = (existing.fullName != null && !existing.fullName.trim().isEmpty())
                            ? existing.fullName.trim()
                            : fallbackName;
                    sessionManager.saveSession(
                            auth.accessToken,
                            auth.refreshToken,
                            auth.user.id,
                            auth.user.email,
                            name
                    );
                    callback.onSuccess(auth);
                    return;
                }

                Map<String, Object> fields = new HashMap<>();
                fields.put("id", auth.user.id);
                fields.put("email", auth.user.email);
                fields.put("full_name", fallbackName);
                String avatarUrl = auth.user.getMetadataAvatarUrl();
                if (!avatarUrl.isEmpty()) {
                    fields.put("avatar_url", avatarUrl);
                }

                profileApi.upsertProfile("resolution=merge-duplicates,return=representation", fields)
                        .enqueue(new Callback<List<UserProfile>>() {
                            @Override
                            public void onResponse(@NonNull Call<List<UserProfile>> call, @NonNull Response<List<UserProfile>> upsertResp) {
                                callback.onSuccess(auth);
                            }

                            @Override
                            public void onFailure(@NonNull Call<List<UserProfile>> call, @NonNull Throwable t) {
                                callback.onSuccess(auth);
                            }
                        });
            }

            @Override
            public void onFailure(@NonNull Call<List<UserProfile>> call, @NonNull Throwable t) {
                callback.onSuccess(auth);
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

    private String resolveDisplayName(AuthResponse.AuthUser user) {
        String metadataName = user.getMetadataFullName();
        if (!metadataName.isEmpty()) {
            return metadataName;
        }
        if (user.email != null && user.email.contains("@")) {
            return user.email.substring(0, user.email.indexOf('@'));
        }
        return "Người dùng CoWallet";
    }
}
