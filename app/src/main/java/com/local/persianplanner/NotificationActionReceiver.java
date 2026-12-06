package com.local.persianplanner;

import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

/** Handles the "done" and "10 minutes later" buttons on a reminder. Not exported. */
public final class NotificationActionReceiver extends BroadcastReceiver {
    static final String ACTION_DONE = "com.local.persianplanner.notification.DONE";
    static final String ACTION_SNOOZE = "com.local.persianplanner.notification.SNOOZE";
    private static final String REFS = "planner_notification_refs";
    static final long SNOOZE_MILLIS = 10L * 60L * 1000L;

    static void rememberRef(Context context, int id, String ref) {
        SharedPreferences prefs = context.getSharedPreferences(REFS, Context.MODE_PRIVATE);
        if (ref == null || ref.length() == 0) {
            prefs.edit().remove(String.valueOf(id)).apply();
        } else {
            prefs.edit().putString(String.valueOf(id), ref).apply();
        }
    }

    static String refFor(Context context, int id) {
        return context.getSharedPreferences(REFS, Context.MODE_PRIVATE).getString(String.valueOf(id), null);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        int id = intent.getIntExtra("id", 0);
        SoundPlayer.stop();
        if (id == 0) {
            return;
        }
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.cancel(id);
        }
        if (ACTION_DONE.equals(intent.getAction())) {
            String ref = refFor(context, id);
            if (ref != null) {
                try {
                    WidgetStore.addPending(context, ref, true);
                } catch (Exception ignored) {
                    // nothing else to do: the app still shows the task as open
                }
                PlannerWidgetProvider.refreshAll(context);
            }
        } else if (ACTION_SNOOZE.equals(intent.getAction())) {
            NotificationStore.Record record = new NotificationStore.Record(
                    id,
                    stringOr(intent.getStringExtra("title"), "برنامه‌ریز"),
                    stringOr(intent.getStringExtra("body"), ""),
                    stringOr(intent.getStringExtra("channelId"), NotificationPublisher.DEFAULT_CHANNEL_ID),
                    stringOr(intent.getStringExtra("sound"), "default"),
                    System.currentTimeMillis() + SNOOZE_MILLIS
            );
            NotificationStore.put(context, record);
            AlarmScheduler.schedule(context, record);
        }
    }

    private static String stringOr(String value, String fallback) {
        return value == null ? fallback : value;
    }
}
