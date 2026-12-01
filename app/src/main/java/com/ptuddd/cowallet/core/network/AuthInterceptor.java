package com.ptuddd.cowallet.core.network;

import androidx.annotation.NonNull;

import com.ptuddd.cowallet.core.config.SupabaseConfig;
import com.ptuddd.cowallet.core.session.SessionManager;

import java.io.IOException;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Tự động gắn các header bắt buộc của Supabase (apikey + Authorization Bearer)
 * cho mọi request Retrofit ở cả 4 module.
 */
public class AuthInterceptor implements Interceptor {

    private final SessionManager sessionManager;

    public AuthInterceptor(SessionManager sessionManager) {
        this.sessionManager = sessionManager;
    }

    @NonNull
    @Override
    public Response intercept(@NonNull Chain chain) throws IOException {
        Request original = chain.request();
        Request.Builder builder = original.newBuilder()
                .header("apikey", SupabaseConfig.getAnonKey())
                .header("Accept", "application/json");

        if (original.header("Authorization") == null) {
            String accessToken = sessionManager.getAccessToken();
            String bearer = (accessToken != null && !accessToken.isEmpty())
                    ? accessToken
                    : SupabaseConfig.getAnonKey();
            builder.header("Authorization", "Bearer " + bearer);
        }

        return chain.proceed(builder.build());
    }
}
