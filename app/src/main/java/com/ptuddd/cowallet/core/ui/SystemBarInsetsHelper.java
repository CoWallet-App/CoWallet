package com.ptuddd.cowallet.core.ui;

import android.app.Activity;
import android.app.Application;
import android.content.res.Configuration;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

public final class SystemBarInsetsHelper {

    private static final String APP_PACKAGE_PREFIX = "com.ptuddd.cowallet.";
    private static final Set<View> APPLIED_VIEWS = Collections.newSetFromMap(new WeakHashMap<>());

    private SystemBarInsetsHelper() {
    }

    public static void register(Application application) {
        application.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
            @Override
            public void onActivityCreated(@NonNull Activity activity, @Nullable Bundle savedInstanceState) {
            }

            @Override
            public void onActivityStarted(@NonNull Activity activity) {
                applyToActivity(activity);
            }

            @Override
            public void onActivityResumed(@NonNull Activity activity) {
            }

            @Override
            public void onActivityPaused(@NonNull Activity activity) {
            }

            @Override
            public void onActivityStopped(@NonNull Activity activity) {
            }

            @Override
            public void onActivitySaveInstanceState(@NonNull Activity activity, @NonNull Bundle outState) {
            }

            @Override
            public void onActivityDestroyed(@NonNull Activity activity) {
            }
        });
    }

    public static void applyToActivity(Activity activity) {
        if (activity == null || !activity.getClass().getName().startsWith(APP_PACKAGE_PREFIX)) {
            return;
        }
        Window window = activity.getWindow();
        if (window == null) {
            return;
        }

        boolean isLightMode = (activity.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) != Configuration.UI_MODE_NIGHT_YES;
        WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(
                window, window.getDecorView());
        controller.setAppearanceLightStatusBars(isLightMode);
        controller.setAppearanceLightNavigationBars(isLightMode);

        ViewGroup contentView = activity.findViewById(android.R.id.content);
        if (contentView == null || contentView.getChildCount() == 0) {
            return;
        }
        View root = contentView.getChildAt(0);
        if (root == null || !APPLIED_VIEWS.add(root)) {
            return;
        }

        final int initialLeft = root.getPaddingLeft();
        final int initialTop = root.getPaddingTop();
        final int initialRight = root.getPaddingRight();
        final int initialBottom = root.getPaddingBottom();
        final boolean handleBottomInChild = activity instanceof MainActivity;

        ViewCompat.setOnApplyWindowInsetsListener(root, (v, windowInsets) -> {
            Insets sysBars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            boolean isEdgeToEdge = Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM
                    || sysBars.top > 0 || sysBars.bottom > 0;
            if (!isEdgeToEdge) {
                v.setPadding(initialLeft, initialTop, initialRight, initialBottom);
                return windowInsets;
            }

            Insets bars = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout()
            );
            Insets ime = windowInsets.getInsets(WindowInsetsCompat.Type.ime());

            int applyLeft = bars.left;
            int applyTop = bars.top;
            int applyRight = bars.right;
            int applyBottom = handleBottomInChild ? 0 : Math.max(bars.bottom, ime.bottom);

            v.setPadding(
                    initialLeft + applyLeft,
                    initialTop + applyTop,
                    initialRight + applyRight,
                    initialBottom + applyBottom
            );

            return windowInsets.inset(applyLeft, applyTop, applyRight, applyBottom);
        });

        ViewCompat.requestApplyInsets(root);
    }
}
