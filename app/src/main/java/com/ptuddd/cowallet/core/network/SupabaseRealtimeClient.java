package com.ptuddd.cowallet.core.network;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.ptuddd.cowallet.core.config.SupabaseConfig;
import com.ptuddd.cowallet.core.session.SessionManager;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;

/**
 * Client thuần Java kết nối Supabase Realtime (Postgres Changes) qua OkHttp WebSocket.
 * Chủ yếu dùng cho Module 3 (Quỹ Nhóm) để đồng bộ tức thời giữa nhiều điện thoại thật.
 * Mọi callback đều được trả về trên Main Thread (an toàn cập nhật UI trực tiếp).
 */
public class SupabaseRealtimeClient {

    public interface RealtimeListener {
        void onConnected();

        void onPostgresChange(String table, String eventType, @Nullable JsonObject record);

        void onError(String message);
    }

    private final OkHttpClient okHttpClient;
    private final SessionManager sessionManager;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final AtomicInteger refCounter = new AtomicInteger(1);

    private WebSocket webSocket;
    private ScheduledExecutorService heartbeatExecutor;

    public SupabaseRealtimeClient(Context context) {
        this.okHttpClient = ApiClient.getOkHttpClient(context)
                .newBuilder()
                .readTimeout(0, TimeUnit.MILLISECONDS)
                .pingInterval(20, TimeUnit.SECONDS)
                .build();
        this.sessionManager = SessionManager.getInstance(context);
    }

    /**
     * Đăng ký lắng nghe thay đổi realtime trên bảng group_expenses và settlements của 1 nhóm.
     */
    public void subscribeToGroup(@NonNull String groupId, @NonNull RealtimeListener listener) {
        disconnect();

        if (!SupabaseConfig.isConfigured()) {
            mainHandler.post(() -> listener.onError("Chưa cấu hình SUPABASE_URL / SUPABASE_ANON_KEY trong local.properties"));
            return;
        }

        Request request = new Request.Builder()
                .url(SupabaseConfig.getRealtimeWebSocketUrl())
                .build();

        webSocket = okHttpClient.newWebSocket(request, new WebSocketListener() {
            @Override
            public void onOpen(@NonNull WebSocket ws, @NonNull Response response) {
                sendJoinGroupChannel(ws, groupId);
                startHeartbeat(ws);
                mainHandler.post(listener::onConnected);
            }

            @Override
            public void onMessage(@NonNull WebSocket ws, @NonNull String text) {
                handleIncomingMessage(text, listener);
            }

            @Override
            public void onFailure(@NonNull WebSocket ws, @NonNull Throwable t, @Nullable Response response) {
                stopHeartbeat();
                String msg = t.getMessage() != null ? t.getMessage() : "Mất kết nối Realtime";
                mainHandler.post(() -> listener.onError(msg));
            }

            @Override
            public void onClosed(@NonNull WebSocket ws, int code, @NonNull String reason) {
                stopHeartbeat();
            }
        });
    }

    private void sendJoinGroupChannel(WebSocket ws, String groupId) {
        JsonArray postgresChanges = new JsonArray();

        JsonObject expenseFilter = new JsonObject();
        expenseFilter.addProperty("event", "*");
        expenseFilter.addProperty("schema", "public");
        expenseFilter.addProperty("table", "group_expenses");
        expenseFilter.addProperty("filter", "group_id=eq." + groupId);
        postgresChanges.add(expenseFilter);

        JsonObject settlementFilter = new JsonObject();
        settlementFilter.addProperty("event", "*");
        settlementFilter.addProperty("schema", "public");
        settlementFilter.addProperty("table", "settlements");
        settlementFilter.addProperty("filter", "group_id=eq." + groupId);
        postgresChanges.add(settlementFilter);

        JsonObject memberFilter = new JsonObject();
        memberFilter.addProperty("event", "*");
        memberFilter.addProperty("schema", "public");
        memberFilter.addProperty("table", "group_members");
        memberFilter.addProperty("filter", "group_id=eq." + groupId);
        postgresChanges.add(memberFilter);

        JsonObject config = new JsonObject();
        config.add("postgres_changes", postgresChanges);

        JsonObject payload = new JsonObject();
        payload.add("config", config);
        String token = sessionManager.getAccessToken();
        if (token != null && !token.isEmpty()) {
            payload.addProperty("access_token", token);
        }

        JsonObject joinMsg = new JsonObject();
        joinMsg.addProperty("topic", "realtime:group_" + groupId);
        joinMsg.addProperty("event", "phx_join");
        joinMsg.add("payload", payload);
        joinMsg.addProperty("ref", String.valueOf(refCounter.getAndIncrement()));

        ws.send(joinMsg.toString());
    }

    private void handleIncomingMessage(String text, RealtimeListener listener) {
        try {
            JsonObject root = JsonParser.parseString(text).getAsJsonObject();
            String event = root.has("event") ? root.get("event").getAsString() : "";
            if (!"postgres_changes".equals(event) || !root.has("payload")) {
                return;
            }

            JsonObject payload = root.getAsJsonObject("payload");
            JsonObject data = payload.has("data") && payload.get("data").isJsonObject()
                    ? payload.getAsJsonObject("data")
                    : payload;

            String table = data.has("table") ? data.get("table").getAsString() : "";
            String eventType = data.has("type") ? data.get("type").getAsString() : "";
            JsonObject record = data.has("record") && data.get("record").isJsonObject()
                    ? data.getAsJsonObject("record")
                    : null;

            mainHandler.post(() -> listener.onPostgresChange(table, eventType, record));
        } catch (Exception ignored) {
            // Bỏ qua các frame phản hồi hệ thống (phx_reply, heartbeat)
        }
    }

    private void startHeartbeat(WebSocket ws) {
        stopHeartbeat();
        heartbeatExecutor = Executors.newSingleThreadScheduledExecutor();
        heartbeatExecutor.scheduleAtFixedRate(() -> {
            if (webSocket != ws) {
                return;
            }
            try {
                JsonObject hb = new JsonObject();
                hb.addProperty("topic", "phoenix");
                hb.addProperty("event", "heartbeat");
                hb.add("payload", new JsonObject());
                hb.addProperty("ref", String.valueOf(refCounter.getAndIncrement()));
                ws.send(hb.toString());
            } catch (Exception ignored) {
            }
        }, 25, 25, TimeUnit.SECONDS);
    }

    private void stopHeartbeat() {
        if (heartbeatExecutor != null && !heartbeatExecutor.isShutdown()) {
            heartbeatExecutor.shutdownNow();
            heartbeatExecutor = null;
        }
    }

    /**
     * Gọi trong onDestroy() hoặc onStop() của Activity/Fragment để đóng socket sạch sẽ.
     */
    public void disconnect() {
        stopHeartbeat();
        if (webSocket != null) {
            webSocket.close(1000, "Client closed");
            webSocket = null;
        }
    }
}
