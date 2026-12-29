package com.local.persianplanner;

import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

/** Handles the "done" and "10 minutes later" buttons on a reminder. Not exported. */
public final class NotificationActionReceiver extends BroadcastReceiver {
    static final String ACTION_DONE = "com.local.persianplanner.notification.DONE";
    static final String ACTION_START = "com.local.persianplanner.notification.START";
    static final String ACTION_MUTE = "com.local.persianplanner.notification.MUTE";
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
        RingService.silence();
        if (id == 0 || ACTION_MUTE.equals(intent.getAction())) {
            return;
        }
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.cancel(id);
        }
        if (ACTION_DONE.equals(intent.getAction())) {
            String ref = refFor(context, id);
            if (ref != null) {
                WidgetActionReceiver.mark(context, ref, true);
                PlannerWidgetProvider.refreshAll(context);
            }
        } else if (ACTION_START.equals(intent.getAction())) {
            String ref = refFor(context, id);
            if (ref != null) {
                ProgressFlow.start(context, ref, plainTitle(intent.getStringExtra("title")), intent.getLongExtra("end", 0));
                PlannerWidgetProvider.refreshAll(context);
            }
        } else if (ACTION_SNOOZE.equals(intent.getAction())) {
            NotificationStore.Record record = new NotificationStore.Record(
                    id,
                    stringOr(intent.getStringExtra("title"), T.t(context, "برنامه‌ریز")),
                    stringOr(intent.getStringExtra("body"), ""),
                    stringOr(intent.getStringExtra("channelId"), NotificationPublisher.DEFAULT_CHANNEL_ID),
                    stringOr(intent.getStringExtra("sound"), "default"),
                    System.currentTimeMillis() + SNOOZE_MILLIS,
                    snoozed(intent.getStringExtra("extra"))
            );
            NotificationStore.put(context, record);
            AlarmScheduler.schedule(context, record);
        }
    }

    /** The reminder's title starts with a clock; the "in progress" notification shows only the task. */
    static String plainTitle(String title) {
        String t = title == null ? "" : title;
        return t.startsWith("⏰") ? t.substring(1).trim() : t;
    }

    static String snoozed(String extra) {
        try {
            org.json.JSONObject o = extra == null || extra.length() == 0 ? new org.json.JSONObject() : new org.json.JSONObject(extra);
            return o.put("snz", true).toString();
        } catch (org.json.JSONException e) {
            return "{\"snz\":true}";
        }
    }

    private static String stringOr(String value, String fallback) {
        return value == null ? fallback : value;
    }
}
