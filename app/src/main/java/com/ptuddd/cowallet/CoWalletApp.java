package com.ptuddd.cowallet;

import android.app.Application;

import com.ptuddd.cowallet.core.ui.SystemBarInsetsHelper;
import com.ptuddd.cowallet.core.utils.ThemeUtils;

public class CoWalletApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        ThemeUtils.applySavedTheme(this);
        SystemBarInsetsHelper.register(this);
    }
}
