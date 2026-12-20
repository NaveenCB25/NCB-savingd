package com.ncb.savings;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import java.time.Duration;
import java.time.ZonedDateTime;
import java.util.concurrent.TimeUnit;

final class NotificationScheduler {
    static final String CHANNEL_ID = "ncb_savings_reminders";
    static final String PREFS = "ncb_notification_preferences";
    static final String KEY_ENABLED = "daily_enabled";
    static final String KEY_MILESTONES = "milestones_enabled";
    private static final String DAILY_WORK = "ncb_daily_savings_reminder";

    private NotificationScheduler() { }

    static void createChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notification_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT);
            channel.setDescription(context.getString(R.string.notification_channel_description));
            context.getSystemService(NotificationManager.class).createNotificationChannel(channel);
        }
    }

    static void applyPreferences(Context context, String owner, boolean enabled, int hour,
                                 boolean milestones) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString("notification_owner", owner)
                .putBoolean(KEY_ENABLED, enabled)
                .putInt("daily_hour", hour)
                .putBoolean(KEY_MILESTONES, milestones)
                .apply();
        if (!enabled) {
            cancelDaily(context);
            return;
        }

        ZonedDateTime now = ZonedDateTime.now();
        ZonedDateTime next = now.withHour(hour).withMinute(0).withSecond(0).withNano(0);
        if (!next.isAfter(now)) {
            next = next.plusDays(1);
        }
        long delayMinutes = Math.max(1, Duration.between(now, next).toMinutes());
        PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(
                ReminderWorker.class, 24, TimeUnit.HOURS)
                .setInitialDelay(delayMinutes, TimeUnit.MINUTES)
                .build();
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                DAILY_WORK, ExistingPeriodicWorkPolicy.UPDATE, request);
    }

    static void cancelDaily(Context context) {
        WorkManager.getInstance(context).cancelUniqueWork(DAILY_WORK);
    }

    static void notifyMilestone(Context context, String owner, int completedCount) {
        if (owner == null || (completedCount != 25 && completedCount != 50
                && completedCount != 75 && completedCount != 100)) {
            return;
        }
        SharedPreferences preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (!preferences.getBoolean(KEY_MILESTONES, true)) {
            return;
        }
        String key = "milestone_" + owner + "_" + completedCount;
        if (preferences.getBoolean(key, false) || !canNotify(context)) {
            return;
        }

        Intent intent = new Intent(context, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                completedCount,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        String title = completedCount == 100
                ? context.getString(R.string.challenge_complete_title)
                : context.getString(R.string.milestone_title, completedCount);
        String message = completedCount == 100
                ? context.getString(R.string.challenge_complete_message)
                : context.getString(R.string.milestone_message, completedCount);
        NotificationCompat.Builder notification = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT);
        NotificationManagerCompat.from(context).notify(5000 + completedCount, notification.build());
        preferences.edit().putBoolean(key, true).apply();
    }

    static void clearMilestones(Context context, String owner) {
        if (owner == null) {
            return;
        }
        SharedPreferences.Editor editor = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit();
        for (int milestone : new int[]{25, 50, 75, 100}) {
            editor.remove("milestone_" + owner + "_" + milestone);
        }
        editor.apply();
    }

    static void clearAccount(Context context, String owner) {
        clearMilestones(context, owner);
        cancelDaily(context);
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply();
    }

    static boolean canNotify(Context context) {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }
}
