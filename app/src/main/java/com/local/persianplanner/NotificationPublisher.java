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
        int vol = volume(record.sound);
        String channelId = record.channelId;
        if (vol >= 0) {
            channelId = "planner-reminders-ownvol";
            ensureChannel(context, channelId, DEFAULT_CHANNEL_NAME, DEFAULT_CHANNEL_DESCRIPTION,
                    NotificationManager.IMPORTANCE_HIGH, "silent");
            SoundPlayer.play(context, soundUri(context, record.sound), vol);
        }
        ensureChannel(
                context,
                channelId,
                DEFAULT_CHANNEL_NAME,
                DEFAULT_CHANNEL_DESCRIPTION,
                NotificationManager.IMPORTANCE_HIGH,
                vol >= 0 ? "silent" : record.sound
        );

        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) {
            throw new IllegalStateException("NotificationManager is unavailable");
        }

        Intent launch = new Intent(context, MainActivity.class);
        launch.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        // 3.3.3: a tap opens the right place: the task's own sheet, today's page, or the evening review
        launch.setAction("com.local.persianplanner.NOTIF_" + record.id);
        launch.putExtra("plannerAction", tapAction(context, record.id));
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
            builder = new Notification.Builder(context, channelId);
        } else {
            builder = new Notification.Builder(context);
            Uri soundUri = vol >= 0 ? null : soundUri(context, record.sound);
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

        String ref = NotificationActionReceiver.refFor(context, record.id);
        if (ref != null) {
            builder.addAction(new Notification.Action.Builder(0, "✓ انجام شد",
                    actionIntent(context, record, NotificationActionReceiver.ACTION_DONE)).build());
        }
        if (record.id < 1800000001) {
            builder.addAction(new Notification.Action.Builder(0, "⏰ ۱۰ دقیقه بعد",
                    actionIntent(context, record, NotificationActionReceiver.ACTION_SNOOZE)).build());
        }

        manager.notify(record.id, builder.build());
    }

    /** What the app opens when this notification is tapped (see runAction in index.html). */
    static String tapAction(Context context, int id) {
        if (id >= 1800000101 && id <= 1800000200) {
            return "evening";
        }
        if (id >= 1800000001) {
            return "today";
        }
        String ref = NotificationActionReceiver.refFor(context, id);
        return ref == null || ref.length() == 0 ? "today" : "task:" + ref;
    }

    private static PendingIntent actionIntent(Context context, NotificationStore.Record record, String action) {
        Intent intent = new Intent(context, NotificationActionReceiver.class);
        intent.setAction(action);
        intent.setData(Uri.parse("planner-reminder://" + record.id + "/" + action));
        intent.putExtra("id", record.id);
        intent.putExtra("title", record.title);
        intent.putExtra("body", record.body);
        intent.putExtra("channelId", record.channelId);
        intent.putExtra("sound", record.sound);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        return PendingIntent.getBroadcast(context, record.id, intent, flags);
    }

    /** "base" or "base|vol=70": with vol the sound is played by the app on the alarm stream at that volume. */
    static String base(String sound) {
        if (sound == null) {
            return "default";
        }
        int bar = sound.indexOf('|');
        return bar < 0 ? sound : sound.substring(0, bar);
    }

    static int volume(String sound) {
        if (sound == null) {
            return -1;
        }
        int at = sound.indexOf("|vol=");
        if (at < 0) {
            return -1;
        }
        try {
            return Math.max(0, Math.min(100, Integer.parseInt(sound.substring(at + 5).replaceAll("[^0-9].*$", ""))));
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    static Uri soundUri(Context context, String sound) {
        sound = base(sound);
        if (sound.startsWith("uri:")) {
            try {
                return Uri.parse(sound.substring(4));
            } catch (Exception e) {
                return RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            }
        }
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
