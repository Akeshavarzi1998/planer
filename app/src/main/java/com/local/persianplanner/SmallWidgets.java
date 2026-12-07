package com.local.persianplanner;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.widget.RemoteViews;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Calendar;

/** The date, "today at a glance" and week widgets. */
final class SmallWidgets {
    private SmallWidgets() {
    }

    static final class Palette {
        final int text, muted, faint, accent, onAccent;

        Palette(boolean dark) {
            text = dark ? 0xFFECEFE8 : 0xFF20302A;
            muted = dark ? 0xFFA9B2AC : 0xFF6B7570;
            faint = dark ? 0xFF858E88 : 0xFF8A938E;
            accent = dark ? 0xFFB5C46A : 0xFF6B7A2E;
            onAccent = 0xFFFFFFFF;
        }
    }

    static void refreshAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        if (manager == null) {
            return;
        }
        for (int id : ids(context, manager, PlannerDateWidgetProvider.class)) {
            updateDate(context, manager, id);
        }
        for (int id : ids(context, manager, PlannerGlanceWidgetProvider.class)) {
            updateGlance(context, manager, id);
        }
        for (int id : ids(context, manager, PlannerWeekWidgetProvider.class)) {
            updateWeek(context, manager, id);
        }
    }

    private static int[] ids(Context context, AppWidgetManager manager, Class<?> type) {
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, type));
        return ids == null ? new int[0] : ids;
    }

    private static void background(Context context, RemoteViews views, String rootId) {
        views.setInt(Res.id(context, rootId), "setBackgroundResource",
                Res.drawable(context, SysConfig.dark(context) ? "widget_bg_dark" : "widget_bg"));
    }

    /** Opens the app straight into quick add ("new") or quick add with the microphone listening ("voice"). */
    static PendingIntent quick(Context context, String action, int code) {
        Intent it = new Intent(context, MainActivity.class);
        it.setAction("com.local.persianplanner.WIDGET_" + action.toUpperCase(java.util.Locale.ROOT));
        it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        it.putExtra("plannerAction", action);
        return PendingIntent.getActivity(context, code, it, PendingIntent.FLAG_UPDATE_CURRENT | immutable());
    }

    static PendingIntent openApp(Context context, int code) {
        Intent launch = new Intent(context, MainActivity.class);
        launch.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        return PendingIntent.getActivity(context, code, launch, PendingIntent.FLAG_UPDATE_CURRENT | immutable());
    }

    private static String leftText(Context context) {
        if (WidgetStore.hidden(context) || WidgetStore.today(context) == null) {
            return "";
        }
        JSONArray items = WidgetStore.todayItems(context);
        int left = items.length() - WidgetStore.doneCount(items);
        if (items.length() == 0) {
            return "امروز کاری نیست";
        }
        return left == 0 ? "همه انجام شد ✓" : PersianDate.fa(left + " کار مانده");
    }

    static void updateDate(Context context, AppWidgetManager manager, int widgetId) {
        RemoteViews v = new FontViews(context, "widget_date");
        Palette p = new Palette(SysConfig.dark(context));
        background(context, v, "date_root");
        PersianDate today = PersianDate.today();
        v.setTextViewText(Res.id(context, "date_weekday"), today.weekdayName());
        v.setTextViewText(Res.id(context, "date_day"), today.dayText());
        v.setTextViewText(Res.id(context, "date_month"), PersianDate.fa(today.monthName() + " " + today.year));
        boolean greg = SysConfig.bool(context, "widgetGreg");
        v.setTextViewText(Res.id(context, "date_greg"), today.gregorianText());
        v.setViewVisibility(Res.id(context, "date_greg"), greg ? android.view.View.VISIBLE : android.view.View.GONE);
        String left = leftText(context);
        v.setTextViewText(Res.id(context, "date_tasks"), left);
        v.setViewVisibility(Res.id(context, "date_tasks"), left.length() > 0 ? android.view.View.VISIBLE : android.view.View.GONE);
        v.setTextColor(Res.id(context, "date_weekday"), p.muted);
        v.setTextColor(Res.id(context, "date_day"), p.accent);
        v.setTextColor(Res.id(context, "date_month"), p.text);
        v.setTextColor(Res.id(context, "date_greg"), p.faint);
        v.setTextColor(Res.id(context, "date_tasks"), p.accent);
        v.setOnClickPendingIntent(Res.id(context, "date_root"), openApp(context, 7501));
        manager.updateAppWidget(widgetId, FontViews.done(v));
    }

    static void updateGlance(Context context, AppWidgetManager manager, int widgetId) {
        RemoteViews v = new FontViews(context, "widget_glance");
        Palette p = new Palette(SysConfig.dark(context));
        background(context, v, "gl_root");
        PersianDate today = PersianDate.today();
        v.setTextViewText(Res.id(context, "gl_weekday"), today.weekdayName());
        v.setTextViewText(Res.id(context, "gl_day"), today.dayText());
        v.setTextViewText(Res.id(context, "gl_month"), today.monthName());
        v.setTextColor(Res.id(context, "gl_weekday"), p.muted);
        v.setTextColor(Res.id(context, "gl_day"), p.accent);
        v.setTextColor(Res.id(context, "gl_month"), p.text);
        v.setTextColor(Res.id(context, "gl_kind"), p.muted);
        v.setTextColor(Res.id(context, "gl_text"), p.text);
        v.setTextColor(Res.id(context, "gl_progress"), p.faint);
        v.setTextColor(Res.id(context, "gl_check"), p.accent);

        String kind, text, progress = "";
        JSONObject item = null;
        if (WidgetStore.hidden(context)) {
            kind = "رمز فعال است";
            text = "برای دیدن کارها، برنامه را باز کنید";
        } else if (WidgetStore.today(context) == null) {
            kind = "برنامه‌ریز";
            text = "یک بار برنامه را باز کنید";
        } else {
            JSONArray items = WidgetStore.todayItems(context);
            int done = WidgetStore.doneCount(items);
            item = WidgetStore.pick(items, null);
            if (items.length() == 0) {
                kind = "امروز";
                text = "کاری ثبت نشده";
            } else if (item == null) {
                kind = "امروز";
                text = "همهٔ کارها انجام شد ✓";
            } else {
                kind = OngoingNotifier.label(item);
                text = item.optString("text");
            }
            if (items.length() > 0) {
                progress = PersianDate.fa(done + " از " + items.length() + " کار انجام شده");
            }
        }
        v.setTextViewText(Res.id(context, "gl_kind"), kind);
        v.setTextViewText(Res.id(context, "gl_text"), text);
        v.setTextViewText(Res.id(context, "gl_progress"), progress);
        v.setViewVisibility(Res.id(context, "gl_progress"), progress.length() > 0 ? android.view.View.VISIBLE : android.view.View.GONE);
        boolean check = item != null && SysConfig.bool(context, "widgetCheck");
        v.setViewVisibility(Res.id(context, "gl_check"), check ? android.view.View.VISIBLE : android.view.View.GONE);
        if (check) {
            Intent tick = new Intent(context, WidgetActionReceiver.class);
            tick.setAction(WidgetActionReceiver.ACTION_TOGGLE);
            tick.putExtra(WidgetActionReceiver.EXTRA_REF, item.optString("ref"));
            tick.putExtra(WidgetActionReceiver.EXTRA_DONE, true);
            v.setOnClickPendingIntent(Res.id(context, "gl_check"), PendingIntent.getBroadcast(context,
                    7600 + (widgetId % 1000), tick, PendingIntent.FLAG_UPDATE_CURRENT | immutable()));
        }
        v.setOnClickPendingIntent(Res.id(context, "gl_root"), openApp(context, 7502));
        boolean quick = SysConfig.bool(context, "widgetQuick");
        // a glance widget shrunk below about three cells has no room for the two buttons
        try {
            int minW = manager.getAppWidgetOptions(widgetId).getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0);
            if (minW > 0 && minW < 200) quick = false;
        } catch (RuntimeException ignored) { }
        v.setViewVisibility(Res.id(context, "gl_quick"), quick ? android.view.View.VISIBLE : android.view.View.GONE);
        if (quick) {
            v.setOnClickPendingIntent(Res.id(context, "gl_add"), quick(context, "new", 7520));
            v.setOnClickPendingIntent(Res.id(context, "gl_mic"), quick(context, "voice", 7521));
        }
        manager.updateAppWidget(widgetId, FontViews.done(v));
    }

    static void updateWeek(Context context, AppWidgetManager manager, int widgetId) {
        RemoteViews v = new FontViews(context, "widget_week");
        Palette p = new Palette(SysConfig.dark(context));
        background(context, v, "wk_root");
        boolean hidden = WidgetStore.hidden(context);
        Calendar cal = Calendar.getInstance();
        PersianDate today = PersianDate.of(cal);
        cal.add(Calendar.DAY_OF_MONTH, -today.weekday); // back to Saturday
        v.setTextViewText(Res.id(context, "wk_title"), PersianDate.fa("این هفته – " + today.monthName() + " " + today.year));
        v.setTextColor(Res.id(context, "wk_title"), p.text);
        for (int i = 0; i < 7; i++) {
            PersianDate d = PersianDate.of(cal);
            boolean isToday = i == today.weekday;
            boolean past = i < today.weekday;
            int cell = Res.id(context, "wk_cell" + i), name = Res.id(context, "wk_name" + i),
                    num = Res.id(context, "wk_num" + i), cnt = Res.id(context, "wk_cnt" + i);
            v.setTextViewText(name, PersianDate.DAYS_SHORT[i]);
            v.setTextViewText(num, d.dayText());
            String count = "";
            JSONObject day = WidgetStore.day(context, WidgetStore.iso(cal));
            if (!hidden && day != null) {
                JSONArray items = WidgetStore.itemsOf(context, day);
                int left = items.length() - WidgetStore.doneCount(items);
                count = items.length() == 0 ? "–" : left == 0 ? "✓" : PersianDate.fa(left + " کار");
            }
            v.setTextViewText(cnt, count);
            v.setInt(cell, "setBackgroundResource", Res.drawable(context, isToday ? "widget_today_bg" : "widget_none"));
            int main = isToday ? p.onAccent : past ? p.faint : p.text;
            v.setTextColor(name, isToday ? p.onAccent : p.muted);
            v.setTextColor(num, main);
            v.setTextColor(cnt, isToday ? p.onAccent : past ? p.faint : p.accent);
            v.setOnClickPendingIntent(cell, openApp(context, 7510 + i));
            cal.add(Calendar.DAY_OF_MONTH, 1);
        }
        v.setOnClickPendingIntent(Res.id(context, "wk_root"), openApp(context, 7503));
        boolean quick = SysConfig.bool(context, "widgetQuick");
        int vis = quick ? android.view.View.VISIBLE : android.view.View.GONE;
        v.setViewVisibility(Res.id(context, "wk_add"), vis);
        v.setViewVisibility(Res.id(context, "wk_mic"), vis);
        if (quick) {
            v.setOnClickPendingIntent(Res.id(context, "wk_add"), quick(context, "new", 7522));
            v.setOnClickPendingIntent(Res.id(context, "wk_mic"), quick(context, "voice", 7523));
        }
        manager.updateAppWidget(widgetId, FontViews.done(v));
    }

    private static int immutable() {
        return Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0;
    }
}
