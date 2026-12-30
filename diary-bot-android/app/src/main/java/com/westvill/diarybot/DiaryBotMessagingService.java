package com.westvill.diarybot;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.media.AudioAttributes;
import android.net.Uri;
import android.os.Build;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.Map;

public class DiaryBotMessagingService extends FirebaseMessagingService {
    private static final String CHANNEL = "diary_messages_v1";

    @Override
    public void onMessageReceived(RemoteMessage remoteMessage) {
        Map<String, String> data = remoteMessage.getData();
        if (!"diary_message".equals(data.get("type"))) return;

        String title = data.get("title");
        String body = data.get("body");
        if (title == null || title.trim().isEmpty()) title = "DIARY BOT";
        if (body == null || body.trim().isEmpty()) body = "Tenés un mensaje nuevo.";

        createMessageChannel();

        Intent openApp = new Intent(this, MainActivity.class);
        openApp.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this, 7301, openApp,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL)
                : new Notification.Builder(this);

        builder.setSmallIcon(R.drawable.ic_diary_bot)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .setPriority(Notification.PRIORITY_HIGH);

        if (Build.VERSION.SDK_INT < 26) {
            Uri sound = Uri.parse("android.resource://" + getPackageName() + "/" + R.raw.diary_reminder);
            builder.setSound(sound).setDefaults(Notification.DEFAULT_VIBRATE);
        }

        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (manager != null) {
            int notificationId = (int) (System.currentTimeMillis() & 0x7fffffff);
            manager.notify(notificationId, builder.build());
        }
    }

    private void createMessageChannel() {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager == null || manager.getNotificationChannel(CHANNEL) != null) return;

        NotificationChannel channel = new NotificationChannel(
                CHANNEL, "Mensajes de DIARY BOT", NotificationManager.IMPORTANCE_HIGH);
        channel.setDescription("Avisos cuando recibís un mensaje nuevo en DIARY BOT.");
        channel.enableVibration(true);
        Uri sound = Uri.parse("android.resource://" + getPackageName() + "/" + R.raw.diary_reminder);
        AudioAttributes audio = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        channel.setSound(sound, audio);
        manager.createNotificationChannel(channel);
    }
}
