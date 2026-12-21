package com.ptuddd.cowallet.analytics.reminder;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.ptuddd.cowallet.R;
import com.ptuddd.cowallet.core.ui.MainActivity;

public class ReminderNotificationWorker extends Worker {

    public static final String CHANNEL_ID = "cowallet_reminders";
    public static final String KEY_TITLE = "reminder_title";
    public static final String KEY_MESSAGE = "reminder_message";
    public static final String KEY_NOTIFICATION_ID = "reminder_notification_id";

    public ReminderNotificationWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        String title = getInputData().getString(KEY_TITLE);
        String message = getInputData().getString(KEY_MESSAGE);
        int notificationId = getInputData().getInt(KEY_NOTIFICATION_ID, (int) (System.currentTimeMillis() & 0x7FFFFFFF));

        if (title == null || title.trim().isEmpty()) {
            title = "Nhắc nhở CoWallet";
        }
        if (message == null || message.trim().isEmpty()) {
            message = "Đừng quên ghi chép thu chi hôm nay nhé!";
        }

        showNotification(getApplicationContext(), notificationId, title, message);
        return Result.success();
    }

    public static void ensureChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager == null) return;
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Nhắc nhở tài chính CoWallet",
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Nhắc ghi chép thu chi hàng ngày, cảnh báo vượt ngân sách và nhắc nhở cá nhân");
            manager.createNotificationChannel(channel);
        }
    }

    public static void showNotification(Context context, int notificationId, String title, String message) {
        ensureChannel(context);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        Intent intent = new Intent(context, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_m1_notification)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent);

        NotificationManagerCompat.from(context).notify(notificationId, builder.build());
    }
}
