package com.westvill.diarybot;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.media.AudioAttributes;
import android.net.Uri;

public class DiaryReminderReceiver extends BroadcastReceiver {
    private static final String CHANNEL = "diary_daily_reminder_v2";
    @Override public void onReceive(Context context, Intent intent) {
        if (!context.getSharedPreferences("diary_reminder", Context.MODE_PRIVATE).getBoolean("enabled", false)) return;
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;
        if (Build.VERSION.SDK_INT >= 26 && manager.getNotificationChannel(CHANNEL) == null) {
            NotificationChannel channel = new NotificationChannel(CHANNEL, "Recordatorio de DIARY BOT", NotificationManager.IMPORTANCE_HIGH);
            channel.enableVibration(true);
            Uri soundUri = Uri.parse("android.resource://" + context.getPackageName() + "/" + R.raw.diary_reminder);
            AudioAttributes audio = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();
            channel.setSound(soundUri, audio);
            manager.createNotificationChannel(channel);
        }
        Intent open = new Intent(context, MainActivity.class);
        open.putExtra("diary_reminder", true);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pending = PendingIntent.getActivity(context, 7102, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(context, CHANNEL) : new Notification.Builder(context);
        builder.setSmallIcon(R.drawable.ic_diary_bot)
                .setContentTitle("DIARY BOT")
                .setContentText("¿Qué cosas nuevas han ocurrido hoy?")
                .setStyle(new Notification.BigTextStyle().bigText("¿Qué cosas nuevas han ocurrido hoy?"))
                .setContentIntent(pending).setAutoCancel(true).setPriority(Notification.PRIORITY_HIGH)
                .setSound(Uri.parse("android.resource://" + context.getPackageName() + "/" + R.raw.diary_reminder));
        manager.notify(7103, builder.build());
    }
}