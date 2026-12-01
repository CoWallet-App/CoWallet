package com.ptuddd.cowallet;

import android.app.Application;

import com.ptuddd.cowallet.core.utils.ThemeUtils;

/**
 * Application entry point của CoWallet.
 * Áp dụng chế độ Sáng/Tối (Light/Dark Mode) đã lưu ngay khi khởi động app.
 */
public class CoWalletApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        ThemeUtils.applySavedTheme(this);
    }
}
