package com.ptuddd.cowallet.auth;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.Locale;

import okhttp3.ResponseBody;
import retrofit2.Response;

public final class AuthErrorParser {

    private AuthErrorParser() {
    }

    public static String parse(Response<?> response, String fallback) {
        if (response == null) {
            return fallback;
        }
        try (ResponseBody errorBody = response.errorBody()) {
            if (errorBody == null) {
                return fallback + " (HTTP " + response.code() + ")";
            }
            String raw = errorBody.string();
            if (raw.trim().isEmpty()) {
                return fallback + " (HTTP " + response.code() + ")";
            }
            JsonElement element = JsonParser.parseString(raw);
            if (element.isJsonObject()) {
                JsonObject obj = element.getAsJsonObject();
                String message = firstNonBlank(obj, "error_description", "msg", "message", "error");
                if (message != null) {
                    return translateMessage(message);
                }
            }
        } catch (Exception ignored) {
        }
        return fallback + " (HTTP " + response.code() + ")";
    }

    public static String translateMessage(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return "Đã xảy ra lỗi không xác định";
        }
        String lower = raw.toLowerCase(Locale.US);
        if (lower.contains("invalid login credentials")) {
            return "Gmail hoặc mật khẩu không chính xác";
        }
        if (lower.contains("email not confirmed")) {
            return "Gmail chưa được xác nhận. Vui lòng nhập mã OTP gửi về Gmail";
        }
        if (lower.contains("user already registered") || lower.contains("already been registered")) {
            return "Gmail này đã được đăng ký tài khoản";
        }
        if (lower.contains("invalid refresh token")
                || lower.contains("refresh_token_not_found")
                || lower.contains("invalid_grant")) {
            return "Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại";
        }
        if (lower.contains("token has expired") || lower.contains("otp_expired") || lower.contains("invalid token")) {
            return "Mã xác nhận không đúng hoặc đã hết hạn";
        }
        if (lower.contains("rate limit") || lower.contains("too many requests") || lower.contains("for security purposes")) {
            return "Bạn thao tác quá nhanh, vui lòng đợi một lát rồi thử lại";
        }
        if (lower.contains("password should be at least")) {
            return "Mật khẩu chưa đủ độ dài tối thiểu";
        }
        if (lower.contains("different from the old password") || lower.contains("same_password")) {
            return "Mật khẩu mới phải khác mật khẩu hiện tại";
        }
        if (lower.contains("unsupported provider") || lower.contains("provider is not enabled")) {
            return "Đăng nhập Google chưa được bật trên Supabase Dashboard";
        }
        if (lower.contains("access_denied")) {
            return "Bạn đã hủy đăng nhập Google";
        }
        return raw;
    }

    public static boolean isEmailNotConfirmed(String message) {
        if (message == null) {
            return false;
        }
        String lower = message.toLowerCase(Locale.US);
        return lower.contains("email not confirmed")
                || lower.contains("gmail chưa được xác nhận")
                || lower.contains("email chưa được xác nhận");
    }

    private static String firstNonBlank(JsonObject obj, String... keys) {
        for (String key : keys) {
            if (obj.has(key) && !obj.get(key).isJsonNull()) {
                String value = obj.get(key).getAsString().trim();
                if (!value.isEmpty()) {
                    return value;
                }
            }
        }
        return null;
    }
}
