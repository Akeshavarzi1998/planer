package com.local.persianplanner;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.StrikethroughSpan;
import android.text.style.StyleSpan;
import android.widget.RemoteViews;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.List;

/**
 * 3.5: the widget the user designs in Settings. Its design is JSON in the settings key "cw":
 * s = sections in order, bg = background colour, op = its opacity 0–100, ac = accent colour,
 * tx = text colour (auto, dark, light), sc = text size, n = how many tasks.
 * The page draws the same design as a live preview (cwPreviewHTML in index.html); keep both in step.
 */
final class CustomWidget {
    static final String DEFAULT = "{\"s\":[\"date\",\"goal\",\"next\",\"tasks\",\"progress\"],\"bg\":\"#FFFFFF\",\"op\":95,\"ac\":\"#6B7A2E\",\"tx\":\"auto\",\"sc\":1,\"n\":4}";

    private final Context context;
    private final JSONObject cfg;
    private final int accent, text, muted;
    private final float scale;
    private RemoteViews root;
    private int box;

    private CustomWidget(Context context) {
        this.context = context;
        JSONObject c;
        try {
            String raw = SysConfig.get(context).optString("cw");
            c = new JSONObject(raw.length() > 2 ? raw : DEFAULT);
        } catch (JSONException e) {
            c = new JSONObject();
        }
        cfg = c;
        accent = color("ac", 0xFF6B7A2E);
        int bg = color("bg", 0xFFFFFFFF);
        String tx = cfg.optString("tx", "auto");
        double light = (0.299 * Color.red(bg) + 0.587 * Color.green(bg) + 0.114 * Color.blue(bg)) / 255;
        boolean darkText = "dark".equals(tx) || (!"light".equals(tx) && light > 0.55);
        text = darkText ? 0xFF20302A : 0xFFF4F6F1;
        muted = darkText ? 0xFF5F6B63 : 0xFFC9D0CA;
        scale = (float) Math.max(0.8, Math.min(1.5, cfg.optDouble("sc", 1)));
    }

    private int color(String key, int fallback) {
        try {
            return 0xFF000000 | Color.parseColor(cfg.optString(key));
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    static void update(Context context, AppWidgetManager manager, int widgetId) {
        RemoteViews views = new CustomWidget(context).build(manager, widgetId);
        manager.updateAppWidget(widgetId, views);
    }

    private RemoteViews build(AppWidgetManager manager, int widgetId) {
        root = new RemoteViews(context.getPackageName(), Res.layout(context, "widget_custom"));
        box = Res.id(context, "cw_box");
        T.direction(context, root, "cw_root");
        int back = Res.id(context, "cw_bg");
        root.setInt(back, "setColorFilter", color("bg", 0xFFFFFFFF));
        root.setInt(back, "setImageAlpha", Math.round(Math.max(0, Math.min(100, cfg.optInt("op", 95))) * 2.55f));
        root.removeAllViews(box);
        root.setOnClickPendingIntent(Res.id(context, "cw_root"), SmallWidgets.openApp(context, 7560));
        // a RemoteViews box does not scroll: only as many tasks as the widget's height can show
        int height = SmallWidgets.option(manager, widgetId, AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT);
        JSONArray sections = cfg.optJSONArray("s");
        int others = sections == null ? 0 : sections.length() - 1;
        int fit = height <= 0 ? 12 : Math.max(1, (int) ((height - 24 - others * 30 * scale) / (30 * scale)));
        if (WidgetStore.hidden(context)) {
            line("🔒", T.t(context, "برای دیدن کارها، برنامه را باز کنید"), false);
        } else if (sections == null || sections.length() == 0) {
            line("", T.t(context, "این ابزارک را در تنظیمات برنامه بچینید"), false);
        } else {
            for (int i = 0; i < sections.length(); i++) {
                section(sections.optString(i), Math.min(fit, Math.max(1, cfg.optInt("n", 4))));
            }
            if (WidgetStore.today(context) == null) {
                line("", T.t(context, "یک بار برنامه را باز کنید"), false);
            }
        }
        return root;
    }

    private void section(String name, int tasks) {
        PersianDate today = PersianDate.today();
        JSONArray items = WidgetStore.todayItems(context);
        boolean known = WidgetStore.today(context) != null;
        if ("date".equals(name)) {
            FontViews v = view("widget_cw_date");
            put(v, "cd_day", T.n(context, today.day), accent);
            put(v, "cd_week", T.weekday(context, today), text);
            put(v, "cd_month", T.month(context, today) + " " + T.n(context, today.year), muted);
            add(v);
        } else if ("dates".equals(name)) {
            line("🌍", Occasions.otherCalendars(context, today, SysConfig.get(context)), false);
        } else if (!known) {
            return;
        } else if ("goal".equals(name)) {
            JSONObject goal = WidgetStore.goal(context);
            if (goal != null) {
                boolean done = goal.optBoolean("d");
                task("g|" + WidgetStore.todayIso(), "🎯 " + goal.optString("t"), "", done, true);
            }
        } else if ("next".equals(name)) {
            JSONObject item = WidgetStore.pick(items, null);
            if (item != null) {
                line("⏭", OngoingNotifier.label(context, item) + ": " + item.optString("text"), true);
            }
        } else if ("tasks".equals(name)) {
            int shown = 0;
            for (int pass = 0; pass < 2; pass++) {
                for (int i = 0; i < items.length() && shown < tasks; i++) {
                    JSONObject x = items.optJSONObject(i);
                    if (x == null || x.optBoolean("done") != (pass == 1)) {
                        continue;
                    }
                    if (pass == 1 && "hide".equals(SysConfig.get(context).optString("widgetDonePos"))) {
                        continue;
                    }
                    task(x.optString("ref"), x.optString("text"), x.optString("time"), pass == 1, x.optInt("priority") == 3);
                    shown++;
                }
            }
            if (items.length() == 0) {
                line("", T.t(context, "برای امروز کاری ثبت نشده."), false);
            } else if (items.length() > shown && shown > 0) {
                line("", T.t(context, "و {0} کار دیگر", items.length() - shown), false);
            }
        } else if ("overdue".equals(name)) {
            int n = WidgetStore.overdue(context).length();
            if (n > 0) {
                line("⌛", T.t(context, "عقب‌افتاده ({0})", n), false);
            }
        } else if ("progress".equals(name)) {
            int done = WidgetStore.doneCount(items);
            if (items.length() > 0) {
                add(bar(T.t(context, "{0} از {1} کار انجام شده", done, items.length()), done, items.length()));
            }
        } else if ("water".equals(name)) {
            int goal = Math.max(1, WidgetStore.data(context).optInt("waterGoal", 8)), n = WidgetStore.water(context);
            FontViews v = bar("💧 " + T.t(context, "{0} از {1} لیوان", n, goal), Math.min(n, goal), goal);
            v.setViewVisibility(Res.id(context, "cb_plus"), android.view.View.VISIBLE);
            v.setTextColor(Res.id(context, "cb_plus"), accent);
            v.setOnClickPendingIntent(Res.id(context, "cb_plus"), SmallWidgets.water(context, 1));
            add(v);
        } else if ("prayer".equals(name)) {
            List<String[]> list = SmallWidgets.prayers(context);
            StringBuilder sb = new StringBuilder();
            for (String[] p : list) {
                if (!"midnight".equals(p[0]) && !"sunset".equals(p[0])) {
                    sb.append(sb.length() > 0 ? "  " : "").append(p[1]).append(' ').append(T.clock(context, Integer.parseInt(p[2])));
                }
            }
            if (sb.length() > 0) {
                line("🕌", sb.toString(), false);
            }
        } else if ("streak".equals(name)) {
            int streak = WidgetStore.data(context).optInt("streak", 0);
            if (streak > 0) {
                line("🔥", T.t(context, "{0} روز موفق پیاپی", streak), false);
            }
        }
    }

    private FontViews view(String layout) {
        FontViews v = new FontViews(context, layout);
        v.scale(scale);
        return v;
    }

    private void put(FontViews v, String id, CharSequence value, int color) {
        v.setTextViewText(Res.id(context, id), value);
        v.setTextColor(Res.id(context, id), color);
    }

    private void add(FontViews v) {
        root.addView(box, FontViews.done(v));
    }

    private void line(String icon, String value, boolean strong) {
        FontViews v = view("widget_cw_line");
        SpannableString s = new SpannableString((icon.length() > 0 ? icon + " " : "") + value);
        if (strong) {
            s.setSpan(new StyleSpan(Typeface.BOLD), 0, s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        put(v, "cl_text", s, strong ? text : muted);
        add(v);
    }

    private FontViews bar(String label, int value, int max) {
        FontViews v = view("widget_cw_bar");
        put(v, "cb_text", label, text);
        v.setProgressBar(Res.id(context, "cb_bar"), max, value, false);
        if (Build.VERSION.SDK_INT >= 31) {
            v.setColorStateList(Res.id(context, "cb_bar"), "setProgressTintList", ColorStateList.valueOf(accent));
        }
        return v;
    }

    private void task(String ref, String value, String time, boolean done, boolean strong) {
        FontViews v = view("widget_cw_task");
        SpannableString s = new SpannableString(value);
        if (done) {
            s.setSpan(new StrikethroughSpan(), 0, s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        } else if (strong) {
            s.setSpan(new StyleSpan(Typeface.BOLD), 0, s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        put(v, "ct_text", s, done ? muted : text);
        put(v, "ct_time", time, accent);
        v.setTextViewText(Res.id(context, "ct_check"), done ? "✓" : "○");
        v.setTextColor(Res.id(context, "ct_check"), accent);
        Intent tick = new Intent(context, WidgetActionReceiver.class);
        tick.setAction(WidgetActionReceiver.ACTION_TOGGLE);
        tick.setData(Uri.parse("planner-widget://custom/" + Uri.encode(ref)));   // one PendingIntent per row
        tick.putExtra(WidgetActionReceiver.EXTRA_REF, ref);
        tick.putExtra(WidgetActionReceiver.EXTRA_DONE, !done);
        v.setOnClickPendingIntent(Res.id(context, "ct_root"), PendingIntent.getBroadcast(context, 7570, tick,
                PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0)));
        add(v);
    }
}
