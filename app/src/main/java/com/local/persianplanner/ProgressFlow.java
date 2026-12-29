package com.local.persianplanner;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Calendar;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;

/**
 * 3.5: a task the user said they started. A quiet notification stays until its end time, then one question asks
 * whether it is done. Only tasks with a start and an end time can be started from their reminder.
 */
final class ProgressFlow {
    static final String CHANNEL = "planner-inprogress";
    static final String CHANNEL_END = "planner-inprogress-end";
    static final String TAG = "inprogress";
    private static final String PREFS = "planner_inprogress";
    private static final String KEY = "tasks";
    /** A task forgotten this long after its end stops being "in progress". */
    private static final long FORGET = 12L * 3600000L;

    private ProgressFlow() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static synchronized JSONObject read(Context context) {
        JSONObject all;
        try {
            all = new JSONObject(prefs(context).getString(KEY, "{}"));
        } catch (JSONException e) {
            return new JSONObject();
        }
        long now = System.currentTimeMillis();
        JSONObject out = new JSONObject();
        Iterator<String> it = all.keys();
        while (it.hasNext()) {
            String ref = it.next();
            JSONObject x = all.optJSONObject(ref);
            if (x != null && Math.max(x.optLong("end"), x.optLong("at")) + FORGET > now) {
                try {
                    out.put(ref, x);
                } catch (JSONException ignored) {
                    // cannot happen: the key is not null
                }
            }
        }
        return out;
    }

    private static synchronized void write(Context context, JSONObject all) {
        prefs(context).edit().putString(KEY, all.toString()).apply();
    }

    static Set<String> refs(Context context) {
        Set<String> out = new HashSet<String>();
        Iterator<String> it = read(context).keys();
        while (it.hasNext()) {
            out.add(it.next());
        }
        return out;
    }

    /** [{ref, title, at, end}] for the page. */
    static JSONArray list(Context context) {
        JSONArray out = new JSONArray();
        JSONObject all = read(context);
        Iterator<String> it = all.keys();
        while (it.hasNext()) {
            out.put(all.optJSONObject(it.next()));
        }
        return out;
    }

    static void start(Context context, String ref, String title, long end) {
        if (ref == null || ref.length() == 0) {
            return;
        }
        try {
            JSONObject all = read(context);
            JSONObject x = new JSONObject().put("ref", ref).put("title", title).put("at", System.currentTimeMillis()).put("end", end);
            all.put(ref, x);
            write(context, all);
            // its remaining reminders are not needed any more
            int id = WidgetStore.reminderId(ref);
            AlarmScheduler.cancel(context, id);
            NotificationStore.remove(context, id);
            show(context, x);
            schedule(context, x);
        } catch (JSONException ignored) {
            // not started
        }
    }

    /** Done, stopped or gone from the planner: the notification and the question disappear. */
    static void finish(Context context, String ref) {
        JSONObject all = read(context);
        if (!all.has(ref)) {
            return;
        }
        all.remove(ref);
        write(context, all);
        int id = WidgetStore.reminderId(ref);
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.cancel(TAG, id);
        }
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarms != null) {
            alarms.cancel(intent(context, ProgressReceiver.ACTION_END, ref));
        }
    }

    /** After a restart or an update: notifications and end alarms come back. */
    static void restore(Context context) {
        JSONArray list = list(context);
        for (int i = 0; i < list.length(); i++) {
            JSONObject x = list.optJSONObject(i);
            if (x == null) {
                continue;
            }
            if (x.optBoolean("asked") || x.optLong("end") > System.currentTimeMillis()) {
                show(context, x);
                schedule(context, x);
            } else {
                ask(context, x.optString("ref"));
            }
        }
    }

    private static void schedule(Context context, JSONObject x) {
        long end = x.optLong("end");
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarms == null || end <= System.currentTimeMillis() || x.optBoolean("asked")) {
            return;
        }
        PendingIntent op = intent(context, ProgressReceiver.ACTION_END, x.optString("ref"));
        if (Build.VERSION.SDK_INT >= 31 && !alarms.canScheduleExactAlarms()) {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, end, op);
        } else if (Build.VERSION.SDK_INT >= 23) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, end, op);
        } else {
            alarms.setExact(AlarmManager.RTC_WAKEUP, end, op);
        }
    }

    /** "Still busy": the quiet notification comes back and nothing is asked again. */
    static void keep(Context context, String ref) {
        JSONObject all = read(context);
        JSONObject x = all.optJSONObject(ref);
        if (x == null) {
            return;
        }
        try {
            x.put("asked", true);
        } catch (JSONException ignored) {
            // constant key
        }
        write(context, all);
        show(context, x);
    }

    private static Notification.Builder builder(Context context, String channel, boolean quiet) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            NotificationChannel c = new NotificationChannel(channel,
                    T.t(context, quiet ? "کار در حال انجام" : "پایان وقت کار"),
                    quiet ? NotificationManager.IMPORTANCE_LOW : NotificationManager.IMPORTANCE_HIGH);
            c.setShowBadge(!quiet);
            if (quiet) {
                c.setSound(null, null);
                c.enableVibration(false);
            }
            manager.createNotificationChannel(c);
            return new Notification.Builder(context, channel);
        }
        Notification.Builder b = new Notification.Builder(context);
        b.setPriority(quiet ? Notification.PRIORITY_LOW : Notification.PRIORITY_HIGH);
        if (!quiet) {
            b.setDefaults(Notification.DEFAULT_ALL);
        }
        return b;
    }

    @SuppressWarnings("deprecation")
    private static void show(Context context, JSONObject x) {
        String ref = x.optString("ref");
        long end = x.optLong("end"), now = System.currentTimeMillis();
        Notification.Builder b = builder(context, CHANNEL, true);
        b.setSmallIcon(Res.drawable(context, "ic_stat_notification"));
        b.setColor(0xFF6B7A2E);
        b.setContentTitle(x.optString("title"));
        b.setContentText(end > now ? T.t(context, "در حال انجام – تا ساعت {0}", clock(context, end)) : T.t(context, "در حال انجام"));
        b.setOngoing(true);
        b.setOnlyAlertOnce(true);
        b.setContentIntent(open(context, ref));
        if (end > now && Build.VERSION.SDK_INT >= 24) {
            b.setWhen(end);
            b.setShowWhen(true);
            b.setUsesChronometer(true);
            b.setChronometerCountDown(true);
        } else {
            b.setWhen(x.optLong("at"));
            b.setShowWhen(true);
            b.setUsesChronometer(true);
        }
        b.addAction(0, "✓ " + T.t(context, "تمام شد"), intent(context, ProgressReceiver.ACTION_DONE, ref));
        b.addAction(0, T.t(context, "فعلاً نه"), intent(context, ProgressReceiver.ACTION_STOP, ref));
        NotificationPublisher.notify(context, TAG, WidgetStore.reminderId(ref), b.build());
    }

    /** The one question when the task's time is over. */
    @SuppressWarnings("deprecation")
    static void ask(Context context, String ref) {
        JSONObject all = read(context);
        JSONObject x = all.optJSONObject(ref);
        if (x == null || x.optBoolean("asked")) {
            return;
        }
        try {
            x.put("asked", true);
        } catch (JSONException ignored) {
            // constant key
        }
        write(context, all);
        Notification.Builder b = builder(context, CHANNEL_END, false);
        b.setSmallIcon(Res.drawable(context, "ic_stat_notification"));
        b.setColor(0xFF6B7A2E);
        b.setContentTitle(T.t(context, "وقت این کار تمام شد؛ انجامش دادی؟"));
        b.setContentText(x.optString("title"));
        b.setAutoCancel(true);
        b.setContentIntent(open(context, ref));
        b.setDeleteIntent(intent(context, ProgressReceiver.ACTION_STOP, ref));
        b.addAction(0, "✓ " + T.t(context, "بله، تمام شد"), intent(context, ProgressReceiver.ACTION_DONE, ref));
        b.addAction(0, T.t(context, "هنوز مشغولم"), intent(context, ProgressReceiver.ACTION_KEEP, ref));
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.cancel(TAG, WidgetStore.reminderId(ref));  // the quiet one, so the question can be heard
        }
        NotificationPublisher.notify(context, TAG, WidgetStore.reminderId(ref), b.build());
    }

    static String clock(Context context, long at) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(at);
        return T.clock(context, c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE));
    }

    private static PendingIntent open(Context context, String ref) {
        Intent launch = new Intent(context, MainActivity.class);
        launch.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        launch.setAction("com.local.persianplanner.INPROGRESS_" + WidgetStore.reminderId(ref));
        launch.putExtra("plannerAction", "task:" + ref);
        return PendingIntent.getActivity(context, 7801, launch, PendingIntent.FLAG_UPDATE_CURRENT | immutable());
    }

    static PendingIntent intent(Context context, String action, String ref) {
        Intent it = new Intent(context, ProgressReceiver.class);
        it.setAction(action);
        it.setData(Uri.parse("planner-progress://task/" + Uri.encode(ref)));   // one PendingIntent per task
        it.putExtra("ref", ref);
        return PendingIntent.getBroadcast(context, 7802, it, PendingIntent.FLAG_UPDATE_CURRENT | immutable());
    }

    private static int immutable() {
        return Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0;
    }
}
