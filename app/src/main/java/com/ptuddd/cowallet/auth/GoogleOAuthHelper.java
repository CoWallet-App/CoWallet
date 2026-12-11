package com.ptuddd.cowallet.auth;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;

import androidx.browser.customtabs.CustomTabColorSchemeParams;
import androidx.browser.customtabs.CustomTabsIntent;
import androidx.core.content.ContextCompat;

import com.ptuddd.cowallet.R;
import com.ptuddd.cowallet.core.config.SupabaseConfig;

import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HashMap;
import java.util.Map;

/**
 * Hỗ trợ đăng nhập / đăng ký bằng Google thông qua Supabase OAuth2 PKCE + Chrome Custom Tabs.
 */
public final class GoogleOAuthHelper {

    public static final String REDIRECT_URI = "cowallet://auth-callback";
    private static final String PREF_NAME = "cowallet_oauth_prefs";
    private static final String KEY_CODE_VERIFIER = "pkce_code_verifier";
    private static final char[] BASE64_URL_ALPHABET =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_".toCharArray();

    public static final class OAuthCallbackResult {
        public final String authCode;
        public final String accessToken;
        public final String refreshToken;
        public final String errorMessage;

        public OAuthCallbackResult(String authCode, String accessToken, String refreshToken, String errorMessage) {
            this.authCode = authCode;
            this.accessToken = accessToken;
            this.refreshToken = refreshToken;
            this.errorMessage = errorMessage;
        }
    }

    private GoogleOAuthHelper() {
    }

    public static String generateCodeVerifier() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return encodeBase64Url(bytes);
    }

    public static String generateCodeChallenge(String verifier) {
        if (verifier == null) {
            return "";
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(verifier.getBytes(StandardCharsets.US_ASCII));
            return encodeBase64Url(hashed);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    public static String buildGoogleAuthorizeUrl(String supabaseBaseUrl, String codeChallenge) {
        String cleanBase = supabaseBaseUrl == null ? "" : supabaseBaseUrl.trim();
        if (!cleanBase.endsWith("/")) {
            cleanBase = cleanBase + "/";
        }
        return cleanBase
                + "auth/v1/authorize?provider=google"
                + "&redirect_to=" + urlEncode(REDIRECT_URI)
                + "&code_challenge=" + urlEncode(codeChallenge)
                + "&code_challenge_method=S256";
    }

    public static void saveCodeVerifier(Context context, String verifier) {
        SharedPreferences prefs = context.getApplicationContext()
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_CODE_VERIFIER, verifier).apply();
    }

    public static String consumeCodeVerifier(Context context) {
        SharedPreferences prefs = context.getApplicationContext()
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        String verifier = prefs.getString(KEY_CODE_VERIFIER, "");
        prefs.edit().remove(KEY_CODE_VERIFIER).apply();
        return verifier;
    }

    public static void launchGoogleSignIn(Context context) {
        String verifier = generateCodeVerifier();
        String challenge = generateCodeChallenge(verifier);
        saveCodeVerifier(context, verifier);

        String authUrl = buildGoogleAuthorizeUrl(SupabaseConfig.getBaseUrl(), challenge);
        Uri uri = Uri.parse(authUrl);

        try {
            int toolbarColor = ContextCompat.getColor(context, R.color.cw_soft_blush);
            CustomTabColorSchemeParams colorParams = new CustomTabColorSchemeParams.Builder()
                    .setToolbarColor(toolbarColor)
                    .build();
            CustomTabsIntent customTabsIntent = new CustomTabsIntent.Builder()
                    .setDefaultColorSchemeParams(colorParams)
                    .setShowTitle(true)
                    .build();
            customTabsIntent.launchUrl(context, uri);
        } catch (ActivityNotFoundException ex) {
            Intent fallbackIntent = new Intent(Intent.ACTION_VIEW, uri);
            context.startActivity(fallbackIntent);
        }
    }

    public static OAuthCallbackResult parseCallbackUri(Uri uri) {
        if (uri == null || !"cowallet".equals(uri.getScheme()) || !"auth-callback".equals(uri.getHost())) {
            return null;
        }

        Map<String, String> fragmentParams = parseParams(uri.getEncodedFragment());

        String errorDesc = firstNonEmpty(
                uri.getQueryParameter("error_description"),
                fragmentParams.get("error_description"),
                uri.getQueryParameter("error"),
                fragmentParams.get("error")
        );
        if (errorDesc != null) {
            return new OAuthCallbackResult(null, null, null, AuthErrorParser.translateMessage(errorDesc));
        }

        String code = firstNonEmpty(uri.getQueryParameter("code"), fragmentParams.get("code"));
        if (code != null) {
            return new OAuthCallbackResult(code, null, null, null);
        }

        String accessToken = firstNonEmpty(fragmentParams.get("access_token"), uri.getQueryParameter("access_token"));
        String refreshToken = firstNonEmpty(fragmentParams.get("refresh_token"), uri.getQueryParameter("refresh_token"));
        if (accessToken != null) {
            return new OAuthCallbackResult(null, accessToken, refreshToken != null ? refreshToken : "", null);
        }

        return new OAuthCallbackResult(null, null, null, "Không nhận được mã xác thực từ Google");
    }

    /**
     * Pure-Java RFC 4648 Base64URL encoding without padding (tương thích minSdk 24 & JVM JUnit).
     */
    static String encodeBase64Url(byte[] input) {
        StringBuilder out = new StringBuilder((input.length * 4 + 2) / 3);
        int i = 0;
        while (i < input.length) {
            int b0 = input[i++] & 0xFF;
            int remaining = input.length - i;
            int b1 = remaining >= 1 ? (input[i++] & 0xFF) : 0;
            int b2 = remaining >= 2 ? (input[i++] & 0xFF) : 0;

            out.append(BASE64_URL_ALPHABET[b0 >> 2]);
            out.append(BASE64_URL_ALPHABET[((b0 & 0x03) << 4) | (b1 >> 4)]);
            if (remaining >= 1) {
                out.append(BASE64_URL_ALPHABET[((b1 & 0x0F) << 2) | (b2 >> 6)]);
            }
            if (remaining >= 2) {
                out.append(BASE64_URL_ALPHABET[b2 & 0x3F]);
            }
        }
        return out.toString();
    }

    private static Map<String, String> parseParams(String raw) {
        Map<String, String> map = new HashMap<>();
        if (raw == null || raw.isEmpty()) {
            return map;
        }
        String[] pairs = raw.split("&");
        for (String pair : pairs) {
            int idx = pair.indexOf('=');
            if (idx > 0) {
                String key = urlDecode(pair.substring(0, idx));
                String value = urlDecode(pair.substring(idx + 1));
                map.put(key, value);
            }
        }
        return map;
    }

    private static String urlEncode(String value) {
        try {
            return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8.name());
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String urlDecode(String value) {
        try {
            return URLDecoder.decode(value, StandardCharsets.UTF_8.name());
        } catch (UnsupportedEncodingException e) {
            return value;
        }
    }

    private static String firstNonEmpty(String... values) {
        for (String val : values) {
            if (val != null && !val.trim().isEmpty()) {
                return val.trim();
            }
        }
        return null;
    }
}
