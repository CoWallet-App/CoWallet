package com.ptuddd.cowallet.core.session;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Quản lý phiên đăng nhập và cài đặt giao diện dùng chung cho cả 4 module.
 * M2, M3, M4 lấy userId / token qua lớp này, không gọi trực tiếp vào UI của M1.
 */
public class SessionManager {

    private static final String PREF_NAME = "cowallet_session_prefs";
    private static final String KEY_ACCESS_TOKEN = "access_token";
    private static final String KEY_REFRESH_TOKEN = "refresh_token";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_USER_EMAIL = "user_email";
    private static final String KEY_USER_NAME = "user_name";
    private static final String KEY_USER_AVATAR = "user_avatar";
    private static final String KEY_USER_PHONE = "user_phone";
    private static final String KEY_BANK_NAME = "bank_name";
    private static final String KEY_BANK_ACCOUNT_NO = "bank_account_no";
    private static final String KEY_DARK_MODE = "dark_mode";

    private static volatile SessionManager instance;
    private final SharedPreferences prefs;

    private SessionManager(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public static SessionManager getInstance(Context context) {
        if (instance == null) {
            synchronized (SessionManager.class) {
                if (instance == null) {
                    instance = new SessionManager(context);
                }
            }
        }
        return instance;
    }

    public void saveSession(String accessToken, String refreshToken, String userId, String email, String fullName) {
        prefs.edit()
                .putString(KEY_ACCESS_TOKEN, accessToken)
                .putString(KEY_REFRESH_TOKEN, refreshToken)
                .putString(KEY_USER_ID, userId)
                .putString(KEY_USER_EMAIL, email)
                .putString(KEY_USER_NAME, fullName)
                .apply();
    }

    public void clearSession() {
        boolean keepDarkMode = isDarkMode();
        prefs.edit()
                .clear()
                .putBoolean(KEY_DARK_MODE, keepDarkMode)
                .apply();
    }

    public boolean isLoggedIn() {
        String token = getAccessToken();
        String uid = getUserId();
        return token != null && !token.isEmpty() && uid != null && !uid.isEmpty();
    }

    public String getAccessToken() {
        return prefs.getString(KEY_ACCESS_TOKEN, "");
    }

    public String getRefreshToken() {
        return prefs.getString(KEY_REFRESH_TOKEN, "");
    }

    public String getUserId() {
        return prefs.getString(KEY_USER_ID, "");
    }

    public String getUserEmail() {
        return prefs.getString(KEY_USER_EMAIL, "");
    }

    public String getUserName() {
        return prefs.getString(KEY_USER_NAME, "");
    }

    public void saveProfileCache(
            String fullName,
            String avatarUrl,
            String phone,
            String bankName,
            String bankAccountNo
    ) {
        SharedPreferences.Editor editor = prefs.edit()
                .putString(KEY_USER_AVATAR, avatarUrl != null ? avatarUrl : "")
                .putString(KEY_USER_PHONE, phone != null ? phone : "")
                .putString(KEY_BANK_NAME, bankName != null ? bankName : "")
                .putString(KEY_BANK_ACCOUNT_NO, bankAccountNo != null ? bankAccountNo : "");
        if (fullName != null && !fullName.trim().isEmpty()) {
            editor.putString(KEY_USER_NAME, fullName.trim());
        }
        editor.apply();
    }

    public String getUserAvatarUrl() {
        return prefs.getString(KEY_USER_AVATAR, "");
    }

    public String getUserPhone() {
        return prefs.getString(KEY_USER_PHONE, "");
    }

    public String getBankName() {
        return prefs.getString(KEY_BANK_NAME, "");
    }

    public String getBankAccountNo() {
        return prefs.getString(KEY_BANK_ACCOUNT_NO, "");
    }

    public void setDarkMode(boolean enabled) {
        prefs.edit().putBoolean(KEY_DARK_MODE, enabled).apply();
    }

    public boolean isDarkMode() {
        return prefs.getBoolean(KEY_DARK_MODE, false);
    }
}
