package com.ptuddd.cowallet.core.utils;

import android.content.Context;

import androidx.appcompat.app.AppCompatDelegate;

import com.ptuddd.cowallet.core.session.SessionManager;

/**
 * Áp dụng và chuyển đổi giao diện Sáng / Tối (Light / Dark Mode).
 */
public final class ThemeUtils {

    private ThemeUtils() {
    }

    public static void applySavedTheme(Context context) {
        boolean dark = SessionManager.getInstance(context).isDarkMode();
        AppCompatDelegate.setDefaultNightMode(
                dark ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO
        );
    }

    public static void toggleDarkMode(Context context, boolean enabled) {
        SessionManager.getInstance(context).setDarkMode(enabled);
        AppCompatDelegate.setDefaultNightMode(
                enabled ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO
        );
    }
}
