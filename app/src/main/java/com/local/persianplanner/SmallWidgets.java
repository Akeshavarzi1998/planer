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
        for (int id : ids(context, manager, PlannerMonthWidgetProvider.class)) {
            updateMonth(context, manager, id);
        }
        for (int id : ids(context, manager, PlannerPrayerWidgetProvider.class)) {
            updatePrayer(context, manager, id);
        }
        for (int id : ids(context, manager, PlannerWaterWidgetProvider.class)) {
            updateWater(context, manager, id);
        }
        for (int id : ids(context, manager, PlannerCustomWidgetProvider.class)) {
            CustomWidget.update(context, manager, id);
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
            return T.t(context, "امروز کاری نیست");
        }
        return left == 0 ? T.t(context, "همه انجام شد") + " ✓" : T.t(context, "{0} کار مانده", left);
    }

    static void updateDate(Context context, AppWidgetManager manager, int widgetId) {
        RemoteViews v = new FontViews(context, "widget_date");
        Palette p = new Palette(SysConfig.dark(context));
        background(context, v, "date_root");
        T.direction(context, v, "date_root");
        PersianDate today = PersianDate.today();
        v.setTextViewText(Res.id(context, "date_weekday"), T.weekday(context, today));
        v.setTextViewText(Res.id(context, "date_day"), T.n(context, today.day));
        v.setTextViewText(Res.id(context, "date_month"), T.month(context, today) + " " + T.n(context, today.year));
        boolean greg = SysConfig.bool(context, "widgetGreg");
        v.setTextViewText(Res.id(context, "date_greg"), T.gregorian(context, today));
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
        T.direction(context, v, "gl_root");
        v.setContentDescription(Res.id(context, "gl_add"), T.t(context, "ثبت سریع"));
        v.setContentDescription(Res.id(context, "gl_mic"), T.t(context, "ثبت با صدا"));
        PersianDate today = PersianDate.today();
        v.setTextViewText(Res.id(context, "gl_weekday"), T.weekday(context, today));
        v.setTextViewText(Res.id(context, "gl_day"), T.n(context, today.day));
        v.setTextViewText(Res.id(context, "gl_month"), T.month(context, today));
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
            kind = T.t(context, "رمز فعال است");
            text = T.t(context, "برای دیدن کارها، برنامه را باز کنید");
        } else if (WidgetStore.today(context) == null) {
            kind = T.t(context, "برنامه‌ریز");
            text = T.t(context, "یک بار برنامه را باز کنید");
        } else {
            JSONArray items = WidgetStore.todayItems(context);
            int done = WidgetStore.doneCount(items);
            item = WidgetStore.pick(items, null);
            if (items.length() == 0) {
                kind = T.t(context, "امروز");
                text = T.t(context, "کاری ثبت نشده");
            } else if (item == null) {
                kind = T.t(context, "امروز");
                text = T.t(context, "همهٔ کارها انجام شد") + " ✓";
            } else {
                kind = OngoingNotifier.label(context, item);
                text = item.optString("text");
            }
            if (items.length() > 0) {
                progress = T.t(context, "{0} از {1} کار انجام شده", done, items.length());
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
            int minW = minWidth(manager, widgetId);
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
        T.direction(context, v, "wk_root");
        v.setContentDescription(Res.id(context, "wk_add"), T.t(context, "ثبت سریع"));
        v.setContentDescription(Res.id(context, "wk_mic"), T.t(context, "ثبت با صدا"));
        boolean hidden = WidgetStore.hidden(context);
        Calendar cal = Calendar.getInstance();
        PersianDate today = PersianDate.of(cal);
        cal.add(Calendar.DAY_OF_MONTH, -today.weekday); // back to Saturday
        v.setTextViewText(Res.id(context, "wk_title"), T.t(context, "این هفته") + " – " + T.month(context, today) + " " + T.n(context, today.year));
        v.setTextColor(Res.id(context, "wk_title"), p.text);
        for (int i = 0; i < 7; i++) {
            PersianDate d = PersianDate.of(cal);
            boolean isToday = i == today.weekday;
            boolean past = i < today.weekday;
            int cell = Res.id(context, "wk_cell" + i), name = Res.id(context, "wk_name" + i),
                    num = Res.id(context, "wk_num" + i), cnt = Res.id(context, "wk_cnt" + i);
            v.setTextViewText(name, shortDay(context, i));
            v.setTextViewText(num, T.n(context, d.day));
            String count = "";
            JSONObject day = WidgetStore.day(context, WidgetStore.iso(cal));
            if (!hidden && day != null) {
                JSONArray items = WidgetStore.itemsOf(context, day);
                int left = items.length() - WidgetStore.doneCount(items);
                count = items.length() == 0 ? "–" : left == 0 ? "✓" : T.t(context, "{0} کار", left);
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

    /** First letters of the weekdays: «ش» … or "Sat" …; index 0 = Saturday. */
    static String shortDay(Context context, int i) {
        return T.t(context, "کوتاه:" + PersianDate.DAYS[i]).replace("کوتاه:" + PersianDate.DAYS[i], PersianDate.DAYS_SHORT[i]);
    }

    /** Width in dp the launcher gives this widget, 0 when unknown. */
    static int minWidth(AppWidgetManager manager, int widgetId) {
        return option(manager, widgetId, AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH);
    }

    static int option(AppWidgetManager manager, int widgetId, String key) {
        try {
            return manager.getAppWidgetOptions(widgetId).getInt(key, 0);
        } catch (RuntimeException e) {
            return 0;
        }
    }

    /** Widget names used by the page (add to home screen). */
    static Class<?> provider(String name) {
        return "list".equals(name) ? PlannerWidgetProvider.class : "progress".equals(name) ? PlannerProgressWidgetProvider.class
                : "date".equals(name) ? PlannerDateWidgetProvider.class : "glance".equals(name) ? PlannerGlanceWidgetProvider.class
                : "week".equals(name) ? PlannerWeekWidgetProvider.class : "month".equals(name) ? PlannerMonthWidgetProvider.class
                : "prayer".equals(name) ? PlannerPrayerWidgetProvider.class : "water".equals(name) ? PlannerWaterWidgetProvider.class
                : "custom".equals(name) ? PlannerCustomWidgetProvider.class : null;
    }

    /** {name, short name, minutes} of today's prayer times the user chose to see; empty when they are off or unknown. */
    static java.util.List<String[]> prayers(Context context) {
        java.util.List<String[]> out = new java.util.ArrayList<String[]>();
        JSONObject day = WidgetStore.today(context), pt = day == null ? null : day.optJSONObject("pray");
        for (int i = 0; pt != null && i < PRAY.length; i++) {
            if (pt.has(PRAY[i][0])) {
                out.add(new String[]{PRAY[i][0], T.t(context, PRAY[i][1]), String.valueOf(pt.optInt(PRAY[i][0]))});
            }
        }
        return out;
    }

    private static final String[][] PRAY = {{"fajr", "صبح"}, {"sunrise", "طلوع"}, {"dhuhr", "ظهر"}, {"asr", "عصر"},
            {"sunset", "غروب"}, {"maghrib", "مغرب"}, {"isha", "عشا"}, {"midnight", "نیمه‌شب"}};

    /** Index of the next prayer time, or -1 when all of today's have passed. */
    static int nextPrayer(java.util.List<String[]> list) {
        int now = WidgetStore.nowMinutes();
        for (int i = 0; i < list.size(); i++) {
            if (!"midnight".equals(list.get(i)[0]) && Integer.parseInt(list.get(i)[2]) > now) {
                return i;
            }
        }
        return -1;
    }

    static void updatePrayer(Context context, AppWidgetManager manager, int widgetId) {
        RemoteViews v = new FontViews(context, "widget_prayer");
        Palette p = new Palette(SysConfig.dark(context));
        background(context, v, "pr_root");
        T.direction(context, v, "pr_root");
        java.util.List<String[]> list = prayers(context);
        while (list.size() > 5) {
            // five fit: the ones people need least go first
            int drop = -1;
            for (String key : new String[]{"midnight", "sunset", "asr", "sunrise", "isha"}) {
                for (int i = 0; i < list.size() && drop < 0; i++) {
                    if (list.get(i)[0].equals(key)) {
                        drop = i;
                    }
                }
            }
            list.remove(Math.max(0, drop));
        }
        int next = nextPrayer(list), now = WidgetStore.nowMinutes();
        String city = WidgetStore.data(context).optString("city");
        v.setTextViewText(Res.id(context, "pr_title"), T.t(context, "اوقات شرعی") + (city.length() > 0 ? " – " + city : ""));
        v.setTextColor(Res.id(context, "pr_title"), p.text);
        String left = "";
        if (next >= 0) {
            left = T.t(context, "بعدی: {0}", list.get(next)[1]);
            PlannerWidgetProvider.scheduleRefresh(context, Integer.parseInt(list.get(next)[2]) + 1);
        }
        v.setTextViewText(Res.id(context, "pr_next"), left);
        v.setTextColor(Res.id(context, "pr_next"), p.accent);
        boolean none = list.isEmpty();
        v.setTextViewText(Res.id(context, "pr_empty"), none ? T.t(context, WidgetStore.hasData(context)
                ? "اوقات شرعی را در تنظیمات برنامه روشن کنید." : "یک بار برنامه را باز کنید") : "");
        v.setTextColor(Res.id(context, "pr_empty"), p.muted);
        v.setViewVisibility(Res.id(context, "pr_empty"), none ? android.view.View.VISIBLE : android.view.View.GONE);
        for (int i = 0; i < 5; i++) {
            int cell = Res.id(context, "pr_cell" + i), name = Res.id(context, "pr_name" + i), time = Res.id(context, "pr_time" + i);
            boolean has = i < list.size();
            v.setViewVisibility(cell, has ? android.view.View.VISIBLE : android.view.View.GONE);
            if (!has) {
                continue;
            }
            boolean hot = i == next, past = Integer.parseInt(list.get(i)[2]) <= now && !"midnight".equals(list.get(i)[0]);
            v.setTextViewText(name, list.get(i)[1]);
            v.setTextViewText(time, T.clock(context, Integer.parseInt(list.get(i)[2])));
            v.setTextColor(name, hot ? p.onAccent : p.muted);
            v.setTextColor(time, hot ? p.onAccent : past ? p.faint : p.text);
            v.setInt(cell, "setBackgroundResource", Res.drawable(context, hot ? "widget_today_bg" : "widget_none"));
        }
        v.setOnClickPendingIntent(Res.id(context, "pr_root"), none ? quick(context, "pset", 7531) : openApp(context, 7530));
        manager.updateAppWidget(widgetId, FontViews.done(v));
    }

    static PendingIntent water(Context context, int n) {
        Intent it = new Intent(context, WidgetActionReceiver.class);
        it.setAction(WidgetActionReceiver.ACTION_WATER);
        it.putExtra("n", n);
        return PendingIntent.getBroadcast(context, n > 0 ? 7541 : 7542, it, PendingIntent.FLAG_UPDATE_CURRENT | immutable());
    }

    static void updateWater(Context context, AppWidgetManager manager, int widgetId) {
        RemoteViews v = new FontViews(context, "widget_water");
        Palette p = new Palette(SysConfig.dark(context));
        background(context, v, "wt_root");
        T.direction(context, v, "wt_root");
        boolean known = WidgetStore.today(context) != null && !WidgetStore.hidden(context);
        int n = WidgetStore.water(context), goal = Math.max(1, WidgetStore.data(context).optInt("waterGoal", 8));
        v.setTextViewText(Res.id(context, "wt_title"), "💧 " + T.t(context, "آب امروز"));
        v.setTextColor(Res.id(context, "wt_title"), p.muted);
        v.setTextViewText(Res.id(context, "wt_count"), !known ? T.t(context, "یک بار برنامه را باز کنید")
                : n >= goal ? T.t(context, "{0} لیوان", n) + " ✓" : T.t(context, "{0} از {1} لیوان", n, goal));
        v.setTextColor(Res.id(context, "wt_count"), p.text);
        v.setProgressBar(Res.id(context, "wt_bar"), goal, Math.min(n, goal), false);
        v.setContentDescription(Res.id(context, "wt_plus"), T.t(context, "یک لیوان بیشتر"));
        v.setContentDescription(Res.id(context, "wt_minus"), T.t(context, "یک لیوان کمتر"));
        int vis = known ? android.view.View.VISIBLE : android.view.View.GONE;
        v.setViewVisibility(Res.id(context, "wt_plus"), vis);
        v.setViewVisibility(Res.id(context, "wt_minus"), vis);
        v.setTextColor(Res.id(context, "wt_plus"), p.accent);
        v.setTextColor(Res.id(context, "wt_minus"), p.muted);
        v.setOnClickPendingIntent(Res.id(context, "wt_plus"), water(context, 1));
        v.setOnClickPendingIntent(Res.id(context, "wt_minus"), water(context, -1));
        v.setOnClickPendingIntent(Res.id(context, "wt_root"), openApp(context, 7540));
        manager.updateAppWidget(widgetId, FontViews.done(v));
    }

    static void updateMonth(Context context, AppWidgetManager manager, int widgetId) {
        RemoteViews v = new FontViews(context, "widget_month");
        boolean dark = SysConfig.dark(context);
        Palette p = new Palette(dark);
        background(context, v, "mo_root");
        T.direction(context, v, "mo_root");
        PersianDate today = PersianDate.today();
        v.setTextViewText(Res.id(context, "mo_title"), T.month(context, today) + " " + T.n(context, today.year));
        v.setTextColor(Res.id(context, "mo_title"), p.text);
        v.setTextViewText(Res.id(context, "mo_left"), leftText(context));
        v.setTextColor(Res.id(context, "mo_left"), p.accent);
        int box = Res.id(context, "mo_rows");
        v.removeAllViews(box);
        RemoteViews head = new RemoteViews(context.getPackageName(), Res.layout(context, "widget_month_row"));
        for (int i = 0; i < 7; i++) {
            RemoteViews c = new FontViews(context, "widget_month_name");
            c.setTextViewText(Res.id(context, "mn_text"), shortDay(context, i));
            c.setTextColor(Res.id(context, "mn_text"), i == 6 ? 0xFFC0504D : p.muted);
            head.addView(Res.id(context, "mr_row"), FontViews.done(c));
        }
        v.addView(box, head);
        JSONObject counts = WidgetStore.hidden(context) ? null : WidgetStore.data(context).optJSONObject("counts");
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, 1 - today.day);          // the 1st of this Persian month
        int lead = PersianDate.of(cal).weekday;
        cal.add(Calendar.DAY_OF_MONTH, -lead);                   // Saturday of its week
        for (int w = 0; w < 6; w++) {
            RemoteViews row = new RemoteViews(context.getPackageName(), Res.layout(context, "widget_month_row"));
            boolean any = false;
            for (int i = 0; i < 7; i++) {
                PersianDate d = PersianDate.of(cal);
                boolean in = d.month == today.month && d.year == today.year, isToday = in && d.day == today.day;
                any |= in;
                String iso = WidgetStore.iso(cal);
                JSONArray n = counts == null ? null : counts.optJSONArray(iso);
                int left = n == null ? 0 : n.optInt(0);
                boolean holiday = i == 6 || (n != null && n.optInt(2) == 1);
                RemoteViews c = new FontViews(context, "widget_month_cell");
                c.setTextViewText(Res.id(context, "mc_num"), in ? T.n(context, d.day) : "");
                c.setTextColor(Res.id(context, "mc_num"), isToday ? p.onAccent : holiday ? 0xFFC0504D : p.text);
                c.setTextViewText(Res.id(context, "mc_dot"), in && left > 0 ? T.n(context, left) : "");
                c.setTextColor(Res.id(context, "mc_dot"), isToday ? p.onAccent : p.accent);
                c.setInt(Res.id(context, "mc_root"), "setBackgroundResource", Res.drawable(context, isToday ? "widget_today_bg" : "widget_none"));
                row.addView(Res.id(context, "mr_row"), FontViews.done(c));
                cal.add(Calendar.DAY_OF_MONTH, 1);
            }
            if (any) {
                v.addView(box, row);
            }
        }
        v.setOnClickPendingIntent(Res.id(context, "mo_root"), quick(context, "month", 7550));
        manager.updateAppWidget(widgetId, FontViews.done(v));
    }

    private static int immutable() {
        return Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0;
    }
}
