package com.ptuddd.cowallet.auth.verify_otp;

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

public class VerifyOtpRepository {

    private final AuthApi authApi;
    private final ProfileApi profileApi;
    private final SessionManager sessionManager;

    public VerifyOtpRepository(Context context) {
        this.authApi = ApiClient.getRetrofit(context).create(AuthApi.class);
        this.profileApi = ApiClient.getRetrofit(context).create(ProfileApi.class);
        this.sessionManager = SessionManager.getInstance(context);
    }

    public void verifySignupOtp(
            String email,
            String otpCode,
            String fullName,
            ResultCallback<AuthResponse> callback
    ) {
        Map<String, String> body = new HashMap<>();
        body.put("email", email);
        body.put("token", otpCode);
        body.put("type", "signup");

        authApi.verifyOtp(body).enqueue(new Callback<AuthResponse>() {
            @Override
            public void onResponse(@NonNull Call<AuthResponse> call, @NonNull Response<AuthResponse> response) {
                if (response.isSuccessful()
                        && response.body() != null
                        && response.body().accessToken != null
                        && !response.body().accessToken.isEmpty()
                        && response.body().user != null) {
                    AuthResponse auth = response.body();
                    String resolvedName = (fullName != null && !fullName.trim().isEmpty())
                            ? fullName.trim()
                            : auth.user.getMetadataFullName();
                    sessionManager.saveSession(
                            auth.accessToken,
                            auth.refreshToken,
                            auth.user.id,
                            auth.user.email,
                            resolvedName
                    );
                    upsertProfile(auth, resolvedName, callback);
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

    public void resendSignupOtp(String email, ResultCallback<Void> callback) {
        Map<String, String> body = new HashMap<>();
        body.put("type", "signup");
        body.put("email", email);

        authApi.resendOtp(body).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if (response.isSuccessful()) {
                    callback.onSuccess(null);
                } else {
                    callback.onError(AuthErrorParser.parse(response, "Không gửi lại được mã xác nhận"));
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Lỗi kết nối mạng");
            }
        });
    }

    private void upsertProfile(AuthResponse auth, String fullName, ResultCallback<AuthResponse> callback) {
        Map<String, Object> fields = new HashMap<>();
        fields.put("id", auth.user.id);
        fields.put("email", auth.user.email);
        fields.put("full_name", fullName);

        profileApi.upsertProfile("resolution=merge-duplicates,return=representation", fields)
                .enqueue(new Callback<List<UserProfile>>() {
                    @Override
                    public void onResponse(@NonNull Call<List<UserProfile>> call, @NonNull Response<List<UserProfile>> response) {
                        callback.onSuccess(auth);
                    }

                    @Override
                    public void onFailure(@NonNull Call<List<UserProfile>> call, @NonNull Throwable t) {
                        callback.onSuccess(auth);
                    }
                });
    }
}
