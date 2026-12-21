package com.ptuddd.cowallet.analytics.personal_chart;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.google.android.material.switchmaterial.SwitchMaterial;
import com.ptuddd.cowallet.R;
import com.ptuddd.cowallet.analytics.reminder.ReminderScheduler;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public final class AnalyticsReminderHelper {

    private AnalyticsReminderHelper() {
    }

    public interface ReminderActionListener {
        void onToggle(AnalyticsReminder reminder, boolean enabled);
        void onDelete(AnalyticsReminder reminder);
    }

    public static void renderReminders(
            Context context,
            LinearLayout container,
            List<AnalyticsReminder> reminders,
            ReminderActionListener listener
    ) {
        if (context == null || container == null) return;
        container.removeAllViews();

        if (reminders == null || reminders.isEmpty()) {
            TextView empty = new TextView(context);
            empty.setText("Chưa có nhắc nhở cá nhân nào.\nNhấn \"+ THÊM NHẮC NHỞ MỚI\" bên dưới để hẹn giờ thông báo.");
            empty.setTextColor(ContextCompat.getColor(context, R.color.cw_text_secondary));
            empty.setTextSize(13);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(context, 16), dp(context, 22), dp(context, 16), dp(context, 22));
            container.addView(empty);
            return;
        }

        for (AnalyticsReminder reminder : reminders) {
            if (reminder == null) continue;
            container.addView(createReminderView(context, reminder, listener));
        }
    }

    private static View createReminderView(
            Context context,
            AnalyticsReminder reminder,
            ReminderActionListener listener
    ) {
        int surface = ContextCompat.getColor(context, R.color.cw_surface);
        int outline = ContextCompat.getColor(context, R.color.cw_outline);
        int textPrimary = ContextCompat.getColor(context, R.color.cw_text_primary);
        int textSecondary = ContextCompat.getColor(context, R.color.cw_text_secondary);
        int primary = ContextCompat.getColor(context, R.color.cw_primary);
        int onPrimary = ContextCompat.getColor(context, R.color.cw_on_primary);
        int red = ContextCompat.getColor(context, R.color.cw_expense);

        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(context, 14), dp(context, 12), dp(context, 14), dp(context, 10));

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(surface);
        bg.setCornerRadius(dp(context, 16));
        bg.setStroke(dp(context, 1), outline);
        card.setBackground(bg);

        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        cardParams.bottomMargin = dp(context, 10);
        card.setLayoutParams(cardParams);

        LinearLayout topRow = new LinearLayout(context);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout info = new LinearLayout(context);
        info.setOrientation(LinearLayout.VERTICAL);

        TextView tvTitle = new TextView(context);
        tvTitle.setText(reminder.title == null || reminder.title.trim().isEmpty() ? "Nhắc nhở" : reminder.title);
        tvTitle.setTextColor(textPrimary);
        tvTitle.setTextSize(14.5f);
        tvTitle.setTypeface(null, Typeface.BOLD);
        info.addView(tvTitle);

        TextView tvTime = new TextView(context);
        tvTime.setText("Hẹn lúc: " + formatReminderTime(reminder.remindAt));
        tvTime.setTextColor(primary);
        tvTime.setTextSize(12.5f);
        tvTime.setTypeface(null, Typeface.BOLD);
        tvTime.setPadding(0, dp(context, 3), 0, 0);
        info.addView(tvTime);

        if (reminder.message != null && !reminder.message.trim().isEmpty()) {
            TextView tvMsg = new TextView(context);
            tvMsg.setText(reminder.message.trim());
            tvMsg.setTextColor(textSecondary);
            tvMsg.setTextSize(12.5f);
            tvMsg.setPadding(0, dp(context, 3), 0, 0);
            info.addView(tvMsg);
        }

        topRow.addView(info, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        SwitchMaterial toggle = new SwitchMaterial(context);
        toggle.setChecked(reminder.isEnabled);
        toggle.setThumbTintList(ColorStateList.valueOf(onPrimary));
        toggle.setTrackTintList(ColorStateList.valueOf(reminder.isEnabled ? primary : outline));
        toggle.setOnCheckedChangeListener((btn, isChecked) -> {
            toggle.setTrackTintList(ColorStateList.valueOf(isChecked ? primary : outline));
            if (listener != null) {
                listener.onToggle(reminder, isChecked);
            }
        });
        topRow.addView(toggle);
        card.addView(topRow);

        TextView tvDelete = new TextView(context);
        tvDelete.setText("Xóa nhắc nhở");
        tvDelete.setTextColor(red);
        tvDelete.setTextSize(12);
        tvDelete.setTypeface(null, Typeface.BOLD);
        tvDelete.setPadding(dp(context, 6), dp(context, 6), dp(context, 4), dp(context, 2));
        LinearLayout.LayoutParams delParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        delParams.gravity = Gravity.END;
        tvDelete.setLayoutParams(delParams);
        tvDelete.setOnClickListener(v -> {
            if (listener != null) listener.onDelete(reminder);
        });
        card.addView(tvDelete);

        return card;
    }

    public static String formatReminderTime(String value) {
        Date date = ReminderScheduler.parseIsoDate(value);
        if (date == null) {
            return value == null || value.trim().isEmpty() ? "Chưa xác định" : value;
        }
        return new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(date);
    }

    private static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
