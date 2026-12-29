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

    /** 3.5: reminders whose sound, length or vibration the app plays itself; the channel stays silent. */
    static final String RING_CHANNEL = "planner-reminders-ring-v35";

    private static void ensureRingChannel(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        NotificationChannel channel = new NotificationChannel(RING_CHANNEL, T.t(context, DEFAULT_CHANNEL_NAME),
                NotificationManager.IMPORTANCE_HIGH);
        channel.setDescription(T.t(context, DEFAULT_CHANNEL_DESCRIPTION));
        channel.setSound(null, null);
        channel.enableVibration(false);
        manager.createNotificationChannel(channel);
    }

    /** Sound (once, at most 20 seconds) and vibration played by the app, without the ring service. */
    static void ringOnce(Context context, NotificationStore.Record record) {
        int vol = volume(record.sound);
        SoundPlayer.play(context, soundUri(context, record.sound), vol < 0 ? 100 : vol);
        Vib.play(context, record.opt().optInt("vib", Vib.NORMAL), 0);
    }

    public static void publish(Context context, NotificationStore.Record record) {
        org.json.JSONObject opt = record.opt();
        context.getSharedPreferences("planner_fired", Context.MODE_PRIVATE).edit()
                .putLong("at", System.currentTimeMillis()).putInt("id", record.id).apply();
        // 3.5: a chosen length or vibration (or an own volume) means the app rings, not the channel
        boolean own = volume(record.sound) >= 0 || opt.has("vib") || opt.optInt("secs", 0) > 0;
        if (own) {
            ensureRingChannel(context);
            if (opt.optInt("secs", 0) > 0 && RingService.start(context, record)) {
                return;
            }
            ringOnce(context, record);
            notify(context, record.id, build(context, record, RING_CHANNEL, false));
            return;
        }
        ensureChannel(context, record.channelId, T.t(context, DEFAULT_CHANNEL_NAME), T.t(context, DEFAULT_CHANNEL_DESCRIPTION),
                NotificationManager.IMPORTANCE_HIGH, record.sound);
        notify(context, record.id, build(context, record, record.channelId, false));
    }

    static void notify(Context context, int id, Notification notification) {
        notify(context, null, id, notification);
    }

    static void notify(Context context, String tag, int id, Notification notification) {
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) {
            return;
        }
        try {
            manager.notify(tag, id, notification);
        } catch (RuntimeException ignored) {
            // a notification the phone refuses must not crash the app
        }
    }

    @SuppressWarnings("deprecation")
    static Notification build(Context context, NotificationStore.Record record, String channelId, boolean ringing) {
        org.json.JSONObject opt = record.opt();
        if (ringing) {
            ensureRingChannel(context);
        }
        Intent launch = new Intent(context, MainActivity.class);
        launch.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        // 3.3.3: a tap opens the right place: the task's own sheet, today's page, or the evening review
        launch.setAction("com.local.persianplanner.NOTIF_" + record.id);
        launch.putExtra("plannerAction", tapAction(context, record.id));
        launch.putExtra("notifId", record.id);
        int pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            pendingFlags |= PendingIntent.FLAG_IMMUTABLE;
        }
        PendingIntent contentIntent = PendingIntent.getActivity(context, record.id, launch, pendingFlags);

        int smallIcon = Res.drawable(context, "ic_stat_notification");
        if (smallIcon == 0) {
            smallIcon = context.getApplicationInfo().icon;
        }

        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder = new Notification.Builder(context, channelId);
        } else {
            builder = new Notification.Builder(context);
            builder.setPriority(Notification.PRIORITY_HIGH);
            if (RING_CHANNEL.equals(channelId)) {
                builder.setDefaults(Notification.DEFAULT_LIGHTS);   // sound and vibration come from the app
            } else {
                Uri soundUri = soundUri(context, record.sound);
                if (soundUri != null) {
                    builder.setSound(soundUri);
                }
                builder.setDefaults(Notification.DEFAULT_VIBRATE | Notification.DEFAULT_LIGHTS);
            }
        }
        if (ringing && Build.VERSION.SDK_INT >= 31) {
            builder.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);
        }

        builder.setSmallIcon(smallIcon)
                .setContentTitle(record.title)
                .setContentText(record.body)
                .setStyle(new Notification.BigTextStyle().bigText(record.body))
                .setContentIntent(contentIntent)
                .setCategory(ringing ? Notification.CATEGORY_ALARM : Notification.CATEGORY_REMINDER)
                .setAutoCancel(true)
                .setWhen(System.currentTimeMillis())
                .setShowWhen(true);
        if (RING_CHANNEL.equals(channelId)) {
            builder.setDeleteIntent(actionIntent(context, record, NotificationActionReceiver.ACTION_MUTE));
        }

        String ref = NotificationActionReceiver.refFor(context, record.id);
        boolean task = ref != null && (ref.startsWith("t|") || ref.startsWith("r|") || ref.startsWith("u|"));
        long end = opt.optLong("end", 0);
        int actions = 0;
        // 3.5: a task with a start and an end can be marked as started; done and 10 minutes later stay
        if (task && end > System.currentTimeMillis() && SysConfig.bool(context, "flow")) {
            builder.addAction(new Notification.Action.Builder(0, "▶ " + T.t(context, "فهمیدم، شروع کردم"),
                    actionIntent(context, record, NotificationActionReceiver.ACTION_START)).build());
            actions++;
        }
        if (record.id < 1800000001) {
            builder.addAction(new Notification.Action.Builder(0, "⏰ " + T.t(context, "۱۰ دقیقه بعد"),
                    actionIntent(context, record, NotificationActionReceiver.ACTION_SNOOZE)).build());
            actions++;
        }
        if (task) {
            builder.addAction(new Notification.Action.Builder(0, "✓ " + T.t(context, "انجام شد"),
                    actionIntent(context, record, NotificationActionReceiver.ACTION_DONE)).build());
            actions++;
        }
        if (ringing && actions < 3) {
            builder.addAction(new Notification.Action.Builder(0, "🔕 " + T.t(context, "قطع صدا"),
                    actionIntent(context, record, NotificationActionReceiver.ACTION_MUTE)).build());
        }
        return builder.build();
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
        if (ref != null && ref.startsWith("cd|")) {
            return "events";
        }
        return ref == null || !(ref.startsWith("t|") || ref.startsWith("u|") || ref.startsWith("r|")) ? "today" : "task:" + ref;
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
        intent.putExtra("extra", record.extra);
        intent.putExtra("end", record.opt().optLong("end", 0));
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
