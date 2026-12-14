package com.ptuddd.cowallet.saving_goal;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;

import androidx.core.content.ContextCompat;

import com.ptuddd.cowallet.R;

import java.util.Locale;

/**
 * Lưu trữ biểu tượng đại diện cho từng Mục tiêu tiết kiệm cục bộ (không làm thay đổi core/model).
 */
public final class SavingGoalIconStore {

    public static final String ICON_LAPTOP = "laptop";
    public static final String ICON_TRAVEL = "travel";
    public static final String ICON_HOME = "home";
    public static final String ICON_VEHICLE = "vehicle";
    public static final String ICON_PIGGY = "piggy";

    private static final String PREF_NAME = "cowallet_saving_goal_icons";

    private SavingGoalIconStore() {
    }

    public static void saveIcon(Context context, String goalId, String iconKey) {
        if (context == null || goalId == null || goalId.isEmpty() || iconKey == null) {
            return;
        }
        SharedPreferences prefs = context.getApplicationContext()
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(goalId, iconKey).apply();
    }

    public static void removeIcon(Context context, String goalId) {
        if (context == null || goalId == null || goalId.isEmpty()) {
            return;
        }
        SharedPreferences prefs = context.getApplicationContext()
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit().remove(goalId).apply();
    }

    public static String getIconKey(Context context, String goalId, String goalName) {
        if (context != null && goalId != null && !goalId.isEmpty()) {
            SharedPreferences prefs = context.getApplicationContext()
                    .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
            String saved = prefs.getString(goalId, null);
            if (saved != null && !saved.isEmpty()) {
                return saved;
            }
        }
        return inferIconFromName(goalName);
    }

    public static String inferIconFromName(String goalName) {
        if (goalName == null) {
            return ICON_PIGGY;
        }
        String lower = goalName.toLowerCase(Locale.ROOT);
        if (lower.contains("laptop") || lower.contains("macbook") || lower.contains("pc")
                || lower.contains("máy tính") || lower.contains("ipad") || lower.contains("điện thoại")) {
            return ICON_LAPTOP;
        }
        if (lower.contains("du lịch") || lower.contains("đà lạt") || lower.contains("biển")
                || lower.contains("bay") || lower.contains("trip") || lower.contains("travel")) {
            return ICON_TRAVEL;
        }
        if (lower.contains("nhà") || lower.contains("phòng trọ") || lower.contains("thuê phòng")
                || lower.contains("trọ") || lower.contains("chung cư") || lower.contains("nội thất")
                || lower.contains("home")) {
            return ICON_HOME;
        }
        if (lower.contains("xe") || lower.contains("moto") || lower.contains("ô tô")
                || lower.contains("bike") || lower.contains("vespa")) {
            return ICON_VEHICLE;
        }
        return ICON_PIGGY;
    }

    public static int resolveDrawable(String iconKey) {
        if (ICON_LAPTOP.equals(iconKey)) {
            return R.drawable.ic_m1_goal_laptop;
        }
        if (ICON_TRAVEL.equals(iconKey)) {
            return R.drawable.ic_m1_goal_travel;
        }
        if (ICON_HOME.equals(iconKey)) {
            return R.drawable.ic_m1_goal_home;
        }
        if (ICON_VEHICLE.equals(iconKey)) {
            return R.drawable.ic_m1_goal_vehicle;
        }
        return R.drawable.ic_m1_goal_piggy;
    }

    public static int resolveTintColor(Context context, String iconKey) {
        if (ICON_LAPTOP.equals(iconKey)) {
            return ContextCompat.getColor(context, R.color.cw_text_primary);
        }
        if (ICON_TRAVEL.equals(iconKey)) {
            return ContextCompat.getColor(context, R.color.cw_secondary);
        }
        if (ICON_HOME.equals(iconKey)) {
            return ContextCompat.getColor(context, R.color.cw_gold);
        }
        if (ICON_VEHICLE.equals(iconKey)) {
            return ContextCompat.getColor(context, R.color.cw_income);
        }
        return Color.parseColor("#FF628B");
    }
}
