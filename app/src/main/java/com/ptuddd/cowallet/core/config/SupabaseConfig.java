
package com.ptuddd.cowallet.core.config;

import com.ptuddd.cowallet.BuildConfig;

public final class SupabaseConfig {

    private static final String FALLBACK_BASE_URL =
            "https://placeholder.supabase.co/";

    private SupabaseConfig() {
    }

    /**
     * Kiểm tra cấu hình Supabase đã được khai báo.
     */
    public static boolean isConfigured() {
        String url = BuildConfig.SUPABASE_URL;
        String key = BuildConfig.SUPABASE_ANON_KEY;

        return url != null
                && !url.trim().isEmpty()
                && url.contains(".supabase.co")
                && key != null
                && key.startsWith("sb_publishable_");
    }

    /**
     * Lấy URL Supabase.
     */
    public static String getBaseUrl() {
        String url = BuildConfig.SUPABASE_URL;

        if (url == null || url.trim().isEmpty()) {
            return FALLBACK_BASE_URL;
        }

        String clean = url.trim();

        return clean.endsWith("/") ? clean : clean + "/";
    }

    /**
     * Lấy Publishable Key từ BuildConfig.
     */
    public static String getAnonKey() {
        String key = BuildConfig.SUPABASE_ANON_KEY;

        return key != null ? key.trim() : "";
    }

    /**
     * Endpoint WebSocket cho Supabase Realtime.
     */
    public static String getRealtimeWebSocketUrl() {
        String httpUrl = getBaseUrl();

        String wsBase = httpUrl.startsWith("https://")
                ? httpUrl.replaceFirst("https://", "wss://")
                : httpUrl.replaceFirst("http://", "ws://");

        return wsBase + "realtime/v1/websocket?apikey="
                + getAnonKey()
                + "&vsn=1.0.0";
    }
}
