package com.ptuddd.cowallet.analytics.reminder;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.work.Data;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import com.ptuddd.cowallet.analytics.personal_chart.AnalyticsReminder;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.TimeUnit;

public final class ReminderScheduler {

    private static final String PREFS_NAME = "cowallet_m4_reminders";
    private static final String KEY_DAILY_ENABLED = "daily_enabled";
    private static final String KEY_DAILY_HOUR = "daily_hour";
    private static final String KEY_DAILY_MINUTE = "daily_minute";
    private static final String KEY_BUDGET_ALERT_ENABLED = "budget_alert_enabled";
    private static final String WORK_DAILY = "cowallet_daily_expense_reminder";
    private static final String WORK_USER_PREFIX = "cowallet_user_reminder_";

    private ReminderScheduler() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static boolean isDailyReminderEnabled(Context context) {
        return prefs(context).getBoolean(KEY_DAILY_ENABLED, false);
    }

    public static int getDailyHour(Context context) {
        return prefs(context).getInt(KEY_DAILY_HOUR, 20);
    }

    public static int getDailyMinute(Context context) {
        return prefs(context).getInt(KEY_DAILY_MINUTE, 30);
    }

    public static boolean isBudgetAlertEnabled(Context context) {
        return prefs(context).getBoolean(KEY_BUDGET_ALERT_ENABLED, true);
    }

    public static void setBudgetAlertEnabled(Context context, boolean enabled) {
        prefs(context).edit().putBoolean(KEY_BUDGET_ALERT_ENABLED, enabled).apply();
    }

    public static void setDailyReminder(Context context, boolean enabled, int hour, int minute) {
        prefs(context).edit()
                .putBoolean(KEY_DAILY_ENABLED, enabled)
                .putInt(KEY_DAILY_HOUR, hour)
                .putInt(KEY_DAILY_MINUTE, minute)
                .apply();

        WorkManager workManager = WorkManager.getInstance(context.getApplicationContext());
        if (!enabled) {
            workManager.cancelUniqueWork(WORK_DAILY);
            return;
        }

        Calendar now = Calendar.getInstance();
        Calendar target = Calendar.getInstance();
        target.set(Calendar.HOUR_OF_DAY, hour);
        target.set(Calendar.MINUTE, minute);
        target.set(Calendar.SECOND, 0);
        target.set(Calendar.MILLISECOND, 0);
        if (!target.after(now)) {
            target.add(Calendar.DAY_OF_YEAR, 1);
        }

        long initialDelayMs = Math.max(1000L, target.getTimeInMillis() - now.getTimeInMillis());
        Data input = new Data.Builder()
                .putString(ReminderNotificationWorker.KEY_TITLE, "Nhắc ghi chép thu chi CoWallet")
                .putString(ReminderNotificationWorker.KEY_MESSAGE,
                        String.format(Locale.getDefault(), "Đã đến %02d:%02d — hãy ghi lại các khoản thu chi hôm nay nhé!", hour, minute))
                .putInt(ReminderNotificationWorker.KEY_NOTIFICATION_ID, 41001)
                .build();

        PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(
                ReminderNotificationWorker.class,
                24, TimeUnit.HOURS
        )
                .setInitialDelay(initialDelayMs, TimeUnit.MILLISECONDS)
                .setInputData(input)
                .build();

        workManager.enqueueUniquePeriodicWork(WORK_DAILY, ExistingPeriodicWorkPolicy.UPDATE, request);
    }

    public static void scheduleUserReminder(Context context, AnalyticsReminder reminder) {
        if (context == null || reminder == null || reminder.id == null) return;
        if (!reminder.isEnabled) {
            cancelUserReminder(context, reminder.id);
            return;
        }

        Date remindDate = parseIsoDate(reminder.remindAt);
        if (remindDate == null) return;

        long now = System.currentTimeMillis();
        long delayMs = remindDate.getTime() - now;
        if (delayMs < -60_000L) {
            cancelUserReminder(context, reminder.id);
            return;
        }
        if (delayMs < 1000L) {
            delayMs = 1000L;
        }

        String title = reminder.title != null && !reminder.title.trim().isEmpty()
                ? reminder.title.trim()
                : "Nhắc nhở CoWallet";
        String message = reminder.message != null && !reminder.message.trim().isEmpty()
                ? reminder.message.trim()
                : "Bạn có một nhắc nhở tài chính đến hạn.";

        Data input = new Data.Builder()
                .putString(ReminderNotificationWorker.KEY_TITLE, title)
                .putString(ReminderNotificationWorker.KEY_MESSAGE, message)
                .putInt(ReminderNotificationWorker.KEY_NOTIFICATION_ID, Math.abs(reminder.id.hashCode()))
                .build();

        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(ReminderNotificationWorker.class)
                .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                .setInputData(input)
                .build();

        WorkManager.getInstance(context.getApplicationContext())
                .enqueueUniqueWork(WORK_USER_PREFIX + reminder.id, ExistingWorkPolicy.REPLACE, request);
    }

    public static void cancelUserReminder(Context context, String reminderId) {
        if (context == null || reminderId == null) return;
        WorkManager.getInstance(context.getApplicationContext())
                .cancelUniqueWork(WORK_USER_PREFIX + reminderId);
    }

    public static void notifyBudgetAlertIfNeeded(Context context, String monthKey, String categoryId, String categoryName, float percent) {
        if (context == null || categoryId == null || !isBudgetAlertEnabled(context)) return;
        if (percent < 80f) return;

        int level = percent >= 100f ? 100 : 80;
        String alertKey = "budget_alert_" + monthKey + "_" + categoryId + "_" + level;
        SharedPreferences sp = prefs(context);
        if (sp.getBoolean(alertKey, false)) return;

        sp.edit().putBoolean(alertKey, true).apply();

        String title = level >= 100
                ? "Vượt ngân sách: " + categoryName
                : "Sắp chạm hạn mức: " + categoryName;
        String message = String.format(
                Locale.getDefault(),
                "Bạn đã chi %.0f%% ngân sách mục %s trong tháng %s.",
                percent, categoryName, monthKey
        );
        ReminderNotificationWorker.showNotification(context, Math.abs(alertKey.hashCode()), title, message);
    }

    public static Date parseIsoDate(String value) {
        if (value == null || value.trim().isEmpty()) return null;
        String clean = value.trim();
        String[] patterns = {
                "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
                "yyyy-MM-dd'T'HH:mm:ssXXX",
                "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                "yyyy-MM-dd'T'HH:mm:ss'Z'",
                "yyyy-MM-dd'T'HH:mm:ss"
        };
        for (String pattern : patterns) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat(pattern, Locale.US);
                if (pattern.endsWith("'Z'")) {
                    sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
                }
                Date d = sdf.parse(clean);
                if (d != null) return d;
            } catch (ParseException ignored) {
            }
        }
        return null;
    }
}
