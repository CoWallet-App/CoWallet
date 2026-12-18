package com.ptuddd.cowallet.core.network;

import android.content.Context;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.ptuddd.cowallet.BuildConfig;
import com.ptuddd.cowallet.core.config.SupabaseConfig;
import com.ptuddd.cowallet.core.session.SessionManager;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Singleton cung cấp Retrofit2 và OkHttpClient kết nối tới Supabase.
 * Mỗi module tự tạo Retrofit API interface riêng và gọi:
 * ApiClient.getRetrofit(context).create(M1AuthWalletApi.class)
 */
public final class ApiClient {

    private static volatile OkHttpClient okHttpClient;
    private static volatile Retrofit retrofit;

    private ApiClient() {
    }

    public static OkHttpClient getOkHttpClient(Context context) {
        if (okHttpClient == null) {
            synchronized (ApiClient.class) {
                if (okHttpClient == null) {
                    HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
                    logging.setLevel(BuildConfig.DEBUG
                            ? HttpLoggingInterceptor.Level.BODY
                            : HttpLoggingInterceptor.Level.NONE);

                    SessionManager session = SessionManager.getInstance(context);
                    okHttpClient = new OkHttpClient.Builder()
                            .addInterceptor(new AuthInterceptor(session))
                            .authenticator(new TokenAuthenticator(context, session))
                            .addInterceptor(logging)
                            .connectTimeout(20, TimeUnit.SECONDS)
                            .readTimeout(20, TimeUnit.SECONDS)
                            .writeTimeout(20, TimeUnit.SECONDS)
                            .build();
                }
            }
        }
        return okHttpClient;
    }

    public static Retrofit getRetrofit(Context context) {
        if (retrofit == null) {
            synchronized (ApiClient.class) {
                if (retrofit == null) {
                    Gson gson = new GsonBuilder()
                            .serializeNulls()
                            .create();

                    retrofit = new Retrofit.Builder()
                            .baseUrl(SupabaseConfig.getBaseUrl())
                            .client(getOkHttpClient(context))
                            .addConverterFactory(GsonConverterFactory.create(gson))
                            .build();
                }
            }
        }
        return retrofit;
    }
}
