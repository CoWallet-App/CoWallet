package com.ptuddd.cowallet.core.network;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.ptuddd.cowallet.R;
import com.ptuddd.cowallet.auth.login.LoginActivity;
import com.ptuddd.cowallet.core.config.SupabaseConfig;
import com.ptuddd.cowallet.core.model.AuthResponse;
import com.ptuddd.cowallet.core.session.SessionManager;

import java.io.IOException;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import okhttp3.Authenticator;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;
import okhttp3.Route;

public class TokenAuthenticator implements Authenticator {

    private static final MediaType JSON_MEDIA_TYPE = MediaType.get("application/json; charset=utf-8");
    private static final Object REFRESH_LOCK = new Object();

    private final Context appContext;
    private final SessionManager sessionManager;
    private final OkHttpClient refreshClient;
    private final Gson gson = new Gson();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public TokenAuthenticator(Context context, SessionManager sessionManager) {
        this.appContext = context.getApplicationContext();
        this.sessionManager = sessionManager;
        this.refreshClient = new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .writeTimeout(15, TimeUnit.SECONDS)
                .build();
    }

    @Nullable
    @Override
    public Request authenticate(@Nullable Route route, @NonNull Response response) {
        if (!SupabaseConfig.isConfigured()) {
            return null;
        }
        if (responseCount(response) >= 2) {
            return null;
        }
        String path = response.request().url().encodedPath();
        if (shouldSkipAutoRefresh(path)) {
            return null;
        }
        if (!sessionManager.isLoggedIn()) {
            return null;
        }

        String failedToken = extractBearerToken(response.request().header("Authorization"));

        synchronized (REFRESH_LOCK) {
            if (!sessionManager.isLoggedIn()) {
                return null;
            }

            String currentToken = sessionManager.getAccessToken();
            if (currentToken != null && !currentToken.isEmpty() && !currentToken.equals(failedToken)) {
                return rebuildRequestWithToken(response.request(), currentToken);
            }

            String refreshToken = sessionManager.getRefreshToken();
            if (refreshToken == null || refreshToken.isEmpty()) {
                handleSessionExpired();
                return null;
            }

            RefreshOutcome outcome = executeRefreshSync(refreshToken);
            if (outcome.status == RefreshOutcome.Status.SUCCESS && outcome.newAccessToken != null) {
                return rebuildRequestWithToken(response.request(), outcome.newAccessToken);
            }
            if (outcome.status == RefreshOutcome.Status.EXPIRED) {
                String latestRefresh = sessionManager.getRefreshToken();
                String latestAccess = sessionManager.getAccessToken();
                if (sessionManager.isLoggedIn()
                        && latestRefresh != null
                        && !latestRefresh.isEmpty()
                        && !latestRefresh.equals(refreshToken)
                        && latestAccess != null
                        && !latestAccess.isEmpty()) {
                    return rebuildRequestWithToken(response.request(), latestAccess);
                }
                handleSessionExpired();
            }
            return null;
        }
    }

    private RefreshOutcome executeRefreshSync(String refreshToken) {
        JsonObject payload = new JsonObject();
        payload.addProperty("refresh_token", refreshToken);

        Request refreshRequest = new Request.Builder()
                .url(SupabaseConfig.getBaseUrl() + "auth/v1/token?grant_type=refresh_token")
                .header("apikey", SupabaseConfig.getAnonKey())
                .header("Authorization", "Bearer " + SupabaseConfig.getAnonKey())
                .header("Accept", "application/json")
                .post(RequestBody.create(payload.toString(), JSON_MEDIA_TYPE))
                .build();

        try (Response refreshResponse = refreshClient.newCall(refreshRequest).execute()) {
            int code = refreshResponse.code();
            if (refreshResponse.isSuccessful()) {
                ResponseBody body = refreshResponse.body();
                String raw = body != null ? body.string() : "";
                AuthResponse auth = gson.fromJson(raw, AuthResponse.class);
                if (auth != null && auth.accessToken != null && !auth.accessToken.isEmpty()) {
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
                    return RefreshOutcome.success(auth.accessToken);
                }
                return RefreshOutcome.expired();
            }
            if (code == 400 || code == 401 || code == 403) {
                return RefreshOutcome.expired();
            }
            return RefreshOutcome.transientError();
        } catch (IOException e) {
            return RefreshOutcome.transientError();
        } catch (Exception e) {
            return RefreshOutcome.transientError();
        }
    }

    private void handleSessionExpired() {
        sessionManager.clearSession();
        mainHandler.post(() -> {
            Toast.makeText(appContext, R.string.m1_session_expired, Toast.LENGTH_LONG).show();
            Intent intent = new Intent(appContext, LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            appContext.startActivity(intent);
        });
    }

    private Request rebuildRequestWithToken(Request original, String accessToken) {
        return original.newBuilder()
                .header("Authorization", "Bearer " + accessToken)
                .build();
    }

    private int responseCount(Response response) {
        int count = 1;
        Response prior = response.priorResponse();
        while (prior != null) {
            count++;
            prior = prior.priorResponse();
        }
        return count;
    }

    public static boolean shouldSkipAutoRefresh(@Nullable String encodedPath) {
        if (encodedPath == null) {
            return false;
        }
        String lower = encodedPath.toLowerCase(Locale.US);
        return lower.contains("/auth/v1/token")
                || lower.contains("/auth/v1/signup")
                || lower.contains("/auth/v1/verify")
                || lower.contains("/auth/v1/recover")
                || lower.contains("/auth/v1/resend")
                || lower.contains("/auth/v1/logout");
    }

    public static String extractBearerToken(@Nullable String authHeader) {
        if (authHeader == null) {
            return "";
        }
        String trimmed = authHeader.trim();
        if (trimmed.length() > 7 && trimmed.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return trimmed.substring(7).trim();
        }
        return "";
    }

    private static final class RefreshOutcome {
        enum Status { SUCCESS, EXPIRED, TRANSIENT_ERROR }

        final Status status;
        @Nullable
        final String newAccessToken;

        private RefreshOutcome(Status status, @Nullable String newAccessToken) {
            this.status = status;
            this.newAccessToken = newAccessToken;
        }

        static RefreshOutcome success(String token) {
            return new RefreshOutcome(Status.SUCCESS, token);
        }

        static RefreshOutcome expired() {
            return new RefreshOutcome(Status.EXPIRED, null);
        }

        static RefreshOutcome transientError() {
            return new RefreshOutcome(Status.TRANSIENT_ERROR, null);
        }
    }
}
