
package com.ptuddd.cowallet.analytics.personal_chart;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

public final class AnalyticsReminderHelper {

    private static final int PINK = Color.rgb(201, 67, 128);
    private static final int DARK_PINK = Color.rgb(113, 54, 79);
    private static final int LIGHT_PINK = Color.rgb(255, 244, 248);

    private AnalyticsReminderHelper() {
    }

    // Callback khi người dùng nhấn nút xóa
    public interface OnDeleteListener {
        void onDelete(AnalyticsReminder reminder);
    }

    // Hiển thị danh sách nhắc nhở lấy từ Supabase
    public static void renderReminders(
            Context context,
            LinearLayout container,
            List<AnalyticsReminder> reminders,
            OnDeleteListener listener
    ) {
        if (context == null || container == null) return;

        container.removeAllViews();

        if (reminders == null || reminders.isEmpty()) {
            TextView empty = new TextView(context);

            empty.setText("✦ Chưa có nhắc nhở nào ✦");
            empty.setTextColor(DARK_PINK);
            empty.setTextSize(14);
            empty.setGravity(Gravity.CENTER);

            empty.setPadding(
                    dp(context, 16),
                    dp(context, 30),
                    dp(context, 16),
                    dp(context, 30)
            );

            container.addView(empty);
            return;
        }

        for (AnalyticsReminder reminder : reminders) {
            if (reminder == null) continue;

            container.addView(
                    createReminderView(
                            context,
                            reminder,
                            listener
                    )
            );
        }
    }

    // Tạo giao diện từng thẻ nhắc nhở
    private static View createReminderView(
            Context context,
            AnalyticsReminder reminder,
            OnDeleteListener listener
    ) {
        LinearLayout card = new LinearLayout(context);

        card.setOrientation(LinearLayout.VERTICAL);

        card.setPadding(
                dp(context, 16),
                dp(context, 15),
                dp(context, 16),
                dp(context, 12)
        );

        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.WHITE);
        background.setCornerRadius(dp(context, 18));
        background.setStroke(dp(context, 1), 0xFFF3C9DC);

        card.setBackground(background);
        card.setElevation(dp(context, 3));

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        cardParams.setMargins(
                0,
                0,
                0,
                dp(context, 12)
        );

        card.setLayoutParams(cardParams);

        // Tiêu đề
        TextView title = new TextView(context);

        title.setText(
                "✦  " + (
                        reminder.title == null
                                ? "Nhắc nhở"
                                : reminder.title
                )
        );

        title.setTextSize(16);
        title.setTextColor(DARK_PINK);
        title.setTypeface(null, Typeface.BOLD);

        card.addView(title);

        // Thời gian
        TextView time = new TextView(context);

        time.setText(
                "◷  Thời gian: " + formatReminderTime(reminder.remindAt)
        );

        time.setTextSize(13);
        time.setTextColor(PINK);
        time.setTypeface(null, Typeface.BOLD);

        time.setPadding(
                0,
                dp(context, 8),
                0,
                dp(context, 6)
        );

        card.addView(time);

        // Mô tả
        if (reminder.message != null
                && !reminder.message.trim().isEmpty()) {

            TextView description = new TextView(context);

            description.setText(reminder.message);
            description.setTextSize(13);
            description.setTextColor(0xFF806477);

            description.setPadding(
                    0,
                    0,
                    0,
                    dp(context, 8)
            );

            card.addView(description);
        }

        // Trạng thái
        TextView status = new TextView(context);

        status.setText(
                reminder.isEnabled
                        ? "● Đang bật"
                        : "● Đã tắt"
        );

        status.setTextSize(12);
        status.setTextColor(
                reminder.isEnabled
                        ? Color.rgb(46, 145, 98)
                        : Color.GRAY
        );

        status.setPadding(
                0,
                dp(context, 3),
                0,
                dp(context, 5)
        );

        card.addView(status);

        // Nút xóa
        Button deleteButton = new Button(context);

        deleteButton.setText("Xóa nhắc nhở");
        deleteButton.setTextSize(12);
        deleteButton.setAllCaps(false);
        deleteButton.setTextColor(PINK);

        deleteButton.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(LIGHT_PINK)
        );

        deleteButton.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDelete(reminder);
            }
        });

        LinearLayout.LayoutParams buttonParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        dp(context, 42)
                );

        buttonParams.gravity = Gravity.END;
        buttonParams.topMargin = dp(context, 5);

        deleteButton.setLayoutParams(buttonParams);

        card.addView(deleteButton);

        return card;
    }

    // Định dạng thời gian từ Supabase
    private static String formatReminderTime(String value) {
        if (value == null || value.trim().isEmpty()) {
            return "Chưa xác định";
        }

        String[] patterns = {
                "yyyy-MM-dd'T'HH:mm:ssXXX",
                "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
                "yyyy-MM-dd'T'HH:mm:ss'Z'",
                "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'"
        };

        for (String pattern : patterns) {
            try {
                SimpleDateFormat input =
                        new SimpleDateFormat(pattern, Locale.US);

                input.setTimeZone(TimeZone.getTimeZone("UTC"));

                Date date = input.parse(value);

                if (date != null) {
                    SimpleDateFormat output =
                            new SimpleDateFormat(
                                    "dd/MM/yyyy HH:mm",
                                    Locale.getDefault()
                            );

                    output.setTimeZone(TimeZone.getDefault());

                    return output.format(date);
                }

            } catch (ParseException ignored) {
            }
        }

        return value;
    }

    // Đổi dp sang pixel
    private static int dp(Context context, int value) {
        return (int) (
                value * context.getResources()
                        .getDisplayMetrics().density
        );
    }
}
