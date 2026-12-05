package com.local.persianplanner;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;

public final class NotificationPublisher {
    public static final String DEFAULT_CHANNEL_ID = "planner-reminders-default-v2";
    public static final String DEFAULT_CHANNEL_NAME = "یادآوری‌ها";
    public static final String DEFAULT_CHANNEL_DESCRIPTION = "یادآوری کارهای برنامه‌ریز";

    private NotificationPublisher() {
    }

    public static void ensureChannel(
            Context context,
            String channelId,
            String channelName,
            String description,
            int importance,
            String sound
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) {
            throw new IllegalStateException("NotificationManager is unavailable");
        }
        NotificationChannel channel = new NotificationChannel(channelId, channelName, importance);
        channel.setDescription(description);
        channel.enableVibration(true);
        Uri soundUri = soundUri(context, sound);
        if (soundUri == null) {
            channel.setSound(null, null);
        } else {
            AudioAttributes attributes = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();
            channel.setSound(soundUri, attributes);
        }
        manager.createNotificationChannel(channel);
    }

    public static void ensureDefaultChannel(Context context) {
        ensureChannel(
                context,
                DEFAULT_CHANNEL_ID,
                DEFAULT_CHANNEL_NAME,
                DEFAULT_CHANNEL_DESCRIPTION,
                NotificationManager.IMPORTANCE_HIGH,
                "default"
        );
    }

    @SuppressWarnings("deprecation")
    public static void publish(Context context, NotificationStore.Record record) {
        ensureChannel(
                context,
                record.channelId,
                DEFAULT_CHANNEL_NAME,
                DEFAULT_CHANNEL_DESCRIPTION,
                NotificationManager.IMPORTANCE_HIGH,
                record.sound
        );

        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) {
            throw new IllegalStateException("NotificationManager is unavailable");
        }

        Intent launch = new Intent(context, MainActivity.class);
        launch.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        int pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            pendingFlags |= PendingIntent.FLAG_IMMUTABLE;
        }
        PendingIntent contentIntent = PendingIntent.getActivity(context, record.id, launch, pendingFlags);

        int smallIcon = context.getResources().getIdentifier(
                "ic_stat_notification",
                "drawable",
                context.getPackageName()
        );
        if (smallIcon == 0) {
            smallIcon = context.getApplicationInfo().icon;
        }

        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder = new Notification.Builder(context, record.channelId);
        } else {
            builder = new Notification.Builder(context);
            Uri soundUri = soundUri(context, record.sound);
            if (soundUri != null) {
                builder.setSound(soundUri);
            }
            builder.setDefaults(Notification.DEFAULT_VIBRATE | Notification.DEFAULT_LIGHTS);
            builder.setPriority(Notification.PRIORITY_HIGH);
        }

        builder.setSmallIcon(smallIcon)
                .setContentTitle(record.title)
                .setContentText(record.body)
                .setStyle(new Notification.BigTextStyle().bigText(record.body))
                .setContentIntent(contentIntent)
                .setAutoCancel(true)
                .setWhen(System.currentTimeMillis())
                .setShowWhen(true);

        manager.notify(record.id, builder.build());
    }

    private static Uri soundUri(Context context, String sound) {
        if ("silent".equals(sound)) {
            return null;
        }
        if (sound == null || sound.length() == 0 || "default".equals(sound)) {
            return RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        }
        int resourceId = context.getResources().getIdentifier(sound, "raw", context.getPackageName());
        if (resourceId == 0) {
            return RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        }
        return Uri.parse("android.resource://" + context.getPackageName() + "/" + resourceId);
    }
}
