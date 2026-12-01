package com.ptuddd.cowallet.core.config;

import com.ptuddd.cowallet.BuildConfig;

/**
 * Đọc cấu hình Supabase từ BuildConfig (được nạp từ file local.properties).
 * Tuyệt đối không hardcode key trực tiếp tại đây.
 */
public final class SupabaseConfig {

    private static final String FALLBACK_BASE_URL = "https://placeholder.supabase.co/";

    private SupabaseConfig() {
    }

    public static boolean isConfigured() {
        String url = BuildConfig.SUPABASE_URL;
        String key = BuildConfig.SUPABASE_ANON_KEY;
        return url != null && !url.isEmpty() && !url.contains("YOUR_")
                && key != null && !key.isEmpty() && !key.contains("YOUR_");
    }

    public static String getBaseUrl() {
        String url = BuildConfig.SUPABASE_URL;
        if (url == null || url.trim().isEmpty()) {
            return FALLBACK_BASE_URL;
        }
        String clean = url.trim();
        return clean.endsWith("/") ? clean : clean + "/";
    }

    public static String getAnonKey() {
        return BuildConfig.SUPABASE_ANON_KEY != null ? BuildConfig.SUPABASE_ANON_KEY.trim() : "";
    }

    /**
     * Endpoint WebSocket cho Supabase Realtime (Phoenix Channels).
     */
    public static String getRealtimeWebSocketUrl() {
        String httpUrl = getBaseUrl();
        String wsBase = httpUrl.startsWith("https://")
                ? httpUrl.replaceFirst("https://", "wss://")
                : httpUrl.replaceFirst("http://", "ws://");
        return wsBase + "realtime/v1/websocket?apikey=" + getAnonKey() + "&vsn=1.0.0";
    }
}
