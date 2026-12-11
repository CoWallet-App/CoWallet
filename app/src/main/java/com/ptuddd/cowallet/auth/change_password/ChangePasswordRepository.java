package com.ptuddd.cowallet.auth.change_password;

import android.content.Context;

import androidx.annotation.NonNull;

import com.ptuddd.cowallet.auth.AuthApi;
import com.ptuddd.cowallet.auth.AuthErrorParser;
import com.ptuddd.cowallet.core.network.ApiClient;
import com.ptuddd.cowallet.core.network.ResultCallback;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ChangePasswordRepository {

    private final AuthApi authApi;

    public ChangePasswordRepository(Context context) {
        this.authApi = ApiClient.getRetrofit(context).create(AuthApi.class);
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
