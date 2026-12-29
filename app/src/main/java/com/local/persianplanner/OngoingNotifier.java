package com.local.persianplanner;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.drawable.Icon;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashSet;
import java.util.Set;

/** The optional persistent "today" notification: shows the current or next task with ✓ and skip buttons. */
final class OngoingNotifier {
    static final int ID = 990001;
    static final String CHANNEL_ID = "planner-today-ongoing";
    private static final String PREFS = "planner_ongoing";

    private OngoingNotifier() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /** Refs skipped today; the list resets on a new day. */
    static synchronized Set<String> skips(Context context) {
        Set<String> result = new HashSet<String>();
        SharedPreferences p = prefs(context);
        if (!WidgetStore.todayIso().equals(p.getString("skipDay", ""))) {
            return result;
        }
        try {
            JSONArray list = new JSONArray(p.getString("skips", "[]"));
            for (int i = 0; i < list.length(); i++) {
                result.add(list.optString(i));
            }
        } catch (JSONException ignored) {
            // empty
        }
        return result;
    }

    static synchronized void skip(Context context, String ref) {
        Set<String> current = skips(context);
        current.add(ref);
        JSONArray list = new JSONArray();
        for (String s : current) {
            list.put(s);
        }
        prefs(context).edit().putString("skipDay", WidgetStore.todayIso()).putString("skips", list.toString()).apply();
    }

    static synchronized void clearSkips(Context context) {
        prefs(context).edit().remove("skips").remove("skipDay").apply();
    }

    static void dismissedToday(Context context) {
        prefs(context).edit().putString("dismissedDay", WidgetStore.todayIso()).apply();
    }

    /** Called when the app itself syncs: a swiped-away notification comes back. */
    static void clearDismissed(Context context) {
        prefs(context).edit().remove("dismissedDay").apply();
    }

    static void refresh(Context context) {
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) {
            return;
        }
        JSONObject cfg = SysConfig.get(context);
        if (!cfg.optBoolean("ongoing")) {
            manager.cancel(ID);
            cancelAlarm(context);
            return;
        }
        scheduleAlarm(context);
        if (WidgetStore.todayIso().equals(prefs(context).getString("dismissedDay", ""))) {
            return;
        }
        if (Build.VERSION.SDK_INT >= 33
                && context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            return;
        }
        try {
            manager.notify(ID, build(context, cfg));
        } catch (RuntimeException ignored) {
            // a broken notification must never crash a widget refresh
        }
    }

    @SuppressWarnings("deprecation")
    private static Notification build(Context context, JSONObject cfg) {
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, T.t(context, "اعلان ثابت امروز"), NotificationManager.IMPORTANCE_LOW);
            channel.setDescription(T.t(context, "کار فعلی یا بعدی امروز، همیشه در نوار اعلان"));
            channel.setShowBadge(false);
            channel.setSound(null, null);
            channel.enableVibration(false);
            manager.createNotificationChannel(channel);
            b = new Notification.Builder(context, CHANNEL_ID);
        } else {
            b = new Notification.Builder(context);
            b.setPriority(Notification.PRIORITY_LOW);
        }
        PersianDate today = PersianDate.today();
        boolean dateIcon = cfg.optBoolean("ongoingDateIcon", true) && Build.VERSION.SDK_INT >= 23;
        if (dateIcon) {
            String mm = cfg.optString("ongoingMonth", "name");
            Bitmap icon = "name".equals(mm) ? DateIcon.bitmap(T.n(context, today.day), T.month(context, today), 96)
                    : "num".equals(mm) ? DateIcon.bitmap(T.n(context, today.month + "/" + today.day), 96)
                    : DateIcon.bitmap(T.n(context, today.day), 96);
            b.setSmallIcon(Icon.createWithBitmap(icon));
        } else {
            b.setSmallIcon(Res.drawable(context, "ic_stat_notification"));
        }
        b.setOngoing(true);
        b.setOnlyAlertOnce(true);
        b.setShowWhen(false);
        b.setColor(0xFF6B7A2E);
        b.setContentIntent(open(context));
        b.setDeleteIntent(action(context, OngoingReceiver.ACTION_DISMISSED, null, 7304));
        boolean lock = cfg.optBoolean("ongoingLock", true);
        b.setVisibility(lock ? Notification.VISIBILITY_PUBLIC : Notification.VISIBILITY_PRIVATE);
        String dateLine = T.weekday(context, today) + " " + T.longDate(context, today);
        boolean dates = cfg.optBoolean("ongoingDates", true);
        String extra = "";
        if (dates) {
            java.util.List<String> occ = Occasions.today(context, today, cfg);
            extra = Occasions.otherCalendars(context, today, cfg);
            if (!occ.isEmpty()) {
                StringBuilder sb = new StringBuilder();
                for (String o : occ) {
                    sb.append(sb.length() > 0 ? (T.rtl(context) ? "، " : ", ") : "").append(T.t(context, o));
                }
                extra = extra + "\n" + sb;
            }
        }
        b.setSubText(dateLine);
        Notification n = buildBody(context, cfg, b, extra);
        return n;
    }

    @SuppressWarnings("deprecation")
    private static Notification buildBody(Context context, JSONObject cfg, Notification.Builder b, String extra) {

        if (WidgetStore.hidden(context)) {
            b.setContentTitle(T.t(context, "برنامه‌ریز"));
            big(b, T.t(context, "رمز برنامه فعال است. برای دیدن کارها، برنامه را باز کنید."), extra);
            return b.build();
        }
        if (WidgetStore.today(context) == null) {
            b.setContentTitle(T.t(context, "برنامه‌ریز"));
            big(b, T.t(context, "برای نمایش کارها، یک بار برنامه را باز کنید."), extra);
            return b.build();
        }
        JSONArray items = WidgetStore.todayItems(context);
        int total = items.length(), done = WidgetStore.doneCount(items);
        String progress = T.t(context, "{0} از {1} کار انجام شده", done, total);
        if (total == 0) {
            b.setContentTitle(T.t(context, "امروز کاری ثبت نشده"));
            big(b, T.t(context, "برای افزودن کار، بزنید."), extra);
            return b.build();
        }
        if (done == total) {
            b.setContentTitle("✓ " + T.t(context, "همهٔ کارهای امروز انجام شد"));
            big(b, progress, extra);
            return b.build();
        }
        Set<String> skip = skips(context);
        JSONObject item = WidgetStore.pick(items, skip);
        if (item == null) {
            b.setContentTitle(T.t(context, "کارهای باقی‌مانده را رد کرده‌اید"));
            big(b, progress, extra);
            b.addAction(0, T.t(context, "نمایش دوباره"), action(context, OngoingReceiver.ACTION_UNSKIP, null, 7305));
            return b.build();
        }
        String ref = item.optString("ref");
        b.setContentTitle(item.optString("text"));
        b.setContentText(label(context, item) + " – " + progress);
        if (!cfg.optBoolean("ongoingList", true)) {
            big(b, label(context, item) + " – " + progress, extra);
        } else {
            Notification.InboxStyle style = new Notification.InboxStyle();
            style.setBigContentTitle(item.optString("text"));
            style.addLine(label(context, item));
            Set<String> seen = new HashSet<String>(skip);
            seen.add(ref);
            for (int n = 0; n < 4; n++) {
                JSONObject other = WidgetStore.pick(items, seen);
                if (other == null) {
                    break;
                }
                seen.add(other.optString("ref"));
                String t = other.optString("time");
                style.addLine((t.length() > 0 ? t + "  " : "") + other.optString("text"));
            }
            if (extra.length() > 0) {
                for (String line : extra.split("\n")) {
                    style.addLine(line);
                }
            }
            style.setSummaryText(progress);
            b.setStyle(style);
        }
        if (cfg.optBoolean("ongoingDone", true)) {
            b.addAction(0, "✓ " + T.t(context, "انجام شد"), action(context, OngoingReceiver.ACTION_DONE, ref, 7301));
        }
        if (cfg.optBoolean("ongoingSkip", true)) {
            b.addAction(0, T.t(context, "رد کردن"), action(context, OngoingReceiver.ACTION_SKIP, ref, 7302));
        }
        return b.build();
    }

    static String label(Context context, JSONObject item) {
        String time = item.optString("time");
        if (item.optBoolean("busy")) {
            return "▶ " + T.t(context, "در حال انجام");
        }
        switch (WidgetStore.kindOf(item)) {
            case WidgetStore.KIND_NOW:
                return T.t(context, "همین الان – ساعت {0}", time);
            case WidgetStore.KIND_NEXT:
                return T.t(context, "کار بعدی – ساعت {0}", time);
            case WidgetStore.KIND_LATE:
                return T.t(context, "وقتش گذشته – ساعت {0}", time);
            default:
                return T.t(context, "کار بدون زمان مشخص");
        }
    }

    private static PendingIntent open(Context context) {
        Intent launch = new Intent(context, MainActivity.class);
        launch.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        launch.setAction("com.local.persianplanner.ONGOING");
        launch.putExtra("plannerAction", "today");
        return PendingIntent.getActivity(context, 7303, launch, PendingIntent.FLAG_UPDATE_CURRENT | immutable());
    }

    private static PendingIntent action(Context context, String name, String ref, int code) {
        Intent intent = new Intent(context, OngoingReceiver.class);
        intent.setAction(name);
        if (ref != null) {
            intent.putExtra("ref", ref);
        }
        return PendingIntent.getBroadcast(context, code, intent, PendingIntent.FLAG_UPDATE_CURRENT | immutable());
    }

    /** Inexact 15-minute refresh so "now / next" follows the clock while the notification is on. */
    private static void scheduleAlarm(Context context) {
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarms == null) {
            return;
        }
        long first = System.currentTimeMillis() + AlarmManager.INTERVAL_FIFTEEN_MINUTES;
        alarms.setInexactRepeating(AlarmManager.RTC, first, AlarmManager.INTERVAL_FIFTEEN_MINUTES,
                action(context, OngoingReceiver.ACTION_REFRESH, null, 7306));
    }

    private static void cancelAlarm(Context context) {
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarms != null) {
            alarms.cancel(action(context, OngoingReceiver.ACTION_REFRESH, null, 7306));
        }
    }

    private static int immutable() {
        return Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0;
    }


    private static void big(Notification.Builder b, String text, String extra) {
        b.setContentText(text);
        if (extra != null && extra.length() > 0) {
            b.setStyle(new Notification.BigTextStyle().bigText(text + "\n" + extra));
        }
    }
}
