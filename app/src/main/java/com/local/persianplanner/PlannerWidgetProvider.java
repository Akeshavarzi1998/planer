package com.local.persianplanner;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.widget.RemoteViews;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Calendar;

public final class PlannerWidgetProvider extends AppWidgetProvider {
    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] appWidgetIds) {
        for (int id : appWidgetIds) {
            update(context, manager, id);
        }
        manager.notifyAppWidgetViewDataChanged(appWidgetIds, Res.id(context, "widget_list"));
        scheduleMidnightRefresh(context);
    }


    static void refreshAll(Context context) {
        PlannerProgressWidgetProvider.refreshAll(context);
        SmallWidgets.refreshAll(context);
        OngoingNotifier.refresh(context);
        TileSupport.requestUpdate(context);
        scheduleMidnightRefresh(context);
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        if (manager == null) {
            return;
        }
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, PlannerWidgetProvider.class));
        if (ids == null || ids.length == 0) {
            return;
        }
        for (int id : ids) {
            update(context, manager, id);
        }
        manager.notifyAppWidgetViewDataChanged(ids, Res.id(context, "widget_list"));
        scheduleMidnightRefresh(context);
    }

    @SuppressWarnings("deprecation")
    private static void update(Context context, AppWidgetManager manager, int widgetId) {
        RemoteViews views = new FontViews(context, "widget_planner");

        boolean browse = SysConfig.bool(context, "widgetDays");
        int off = browse ? WidgetStore.viewOffset(context) : 0;
        JSONObject day = off == 0 ? WidgetStore.today(context) : WidgetStore.viewDay(context);
        boolean hidden = WidgetStore.hidden(context);
        String title = day != null && day.optString("label").length() > 0 ? day.optString("label") : "کارهای امروز";
        if (off != 0 && day != null) {
            title = title + (off == -1 ? " (دیروز)" : off == 1 ? " (فردا)" : "");
        }
        views.setTextViewText(Res.id(context, "widget_title"), title);

        JSONArray items = WidgetStore.itemsOf(context, day);
        int done = 0;
        for (int index = 0; index < items.length(); index++) {
            JSONObject item = items.optJSONObject(index);
            if (item != null && item.optBoolean("done")) {
                done++;
            }
        }
        views.setTextViewText(Res.id(context, "widget_count"),
                items.length() == 0 ? "" : persianDigits(done + " از " + items.length()));

        String empty;
        if (hidden) {
            empty = "رمز برنامه فعال است. برای دیدن کارها، برنامه را باز کنید.";
        } else if (!WidgetStore.hasData(context) || day == null) {
            empty = "برای نمایش کارها، یک بار برنامه را باز کنید.";
        } else {
            empty = off == 0 ? "برای امروز کاری ثبت نشده." : "برای این روز کاری ثبت نشده.";
        }
        views.setTextViewText(Res.id(context, "widget_empty"), empty);
        // 3.3.3: the empty line shows only when the list really is empty (a drawn-font twin used to stay on top of the tasks)
        boolean showEmpty = hidden || items.length() == 0;
        views.setViewVisibility(Res.id(context, "widget_empty"), showEmpty ? android.view.View.VISIBLE : android.view.View.GONE);
        // 3.3.3: every task of the day done → a short "well done" line under the header
        boolean allDone = !hidden && items.length() > 0 && done == items.length() && SysConfig.bool(context, "widgetDoneMsg");
        views.setTextViewText(Res.id(context, "widget_done"), allDone
                ? (off == 0 ? "🎉 کارهای امروز با موفقیت انجام شد" : off < 0 ? "✓ کارهای این روز انجام شد" : "✓ کارهای این روز از قبل انجام شده")
                : "");
        views.setViewVisibility(Res.id(context, "widget_done_box"), allDone ? android.view.View.VISIBLE : android.view.View.GONE);
        boolean dark = SysConfig.dark(context);
        views.setTextColor(Res.id(context, "widget_done"), dark ? 0xFFC9D88A : 0xFF4E6B1E);
        views.setInt(Res.id(context, "widget_root"), "setBackgroundResource",
                Res.drawable(context, dark ? "widget_bg_dark" : "widget_bg"));
        views.setTextColor(Res.id(context, "widget_empty"), dark ? 0xFFA9B2AC : 0xFF6B7570);

        Intent service = new Intent(context, PlannerWidgetService.class);
        service.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId);
        service.setData(Uri.parse(service.toUri(Intent.URI_INTENT_SCHEME)));
        views.setRemoteAdapter(Res.id(context, "widget_list"), service);

        Intent toggle = new Intent(context, WidgetActionReceiver.class);
        toggle.setAction(WidgetActionReceiver.ACTION_TOGGLE);
        int mutable = Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0;
        views.setPendingIntentTemplate(Res.id(context, "widget_list"), PendingIntent.getBroadcast(
                context, 7100, toggle, PendingIntent.FLAG_UPDATE_CURRENT | mutable));

        PendingIntent open = openApp(context);
        views.setOnClickPendingIntent(Res.id(context, "widget_header"), open);
        // 3.3.3: arrows to see other days; a tap on the title of another day goes back to today
        boolean arrows = browse && !hidden;
        views.setViewVisibility(Res.id(context, "widget_prev"), arrows && WidgetStore.hasOffset(context, off - 1) ? android.view.View.VISIBLE : android.view.View.INVISIBLE);
        views.setViewVisibility(Res.id(context, "widget_next"), arrows && WidgetStore.hasOffset(context, off + 1) ? android.view.View.VISIBLE : android.view.View.INVISIBLE);
        if (!browse || hidden) {
            views.setViewVisibility(Res.id(context, "widget_prev"), android.view.View.GONE);
            views.setViewVisibility(Res.id(context, "widget_next"), android.view.View.GONE);
        }
        views.setOnClickPendingIntent(Res.id(context, "widget_prev"), dayAction(context, WidgetActionReceiver.ACTION_PREV, 7105));
        views.setOnClickPendingIntent(Res.id(context, "widget_next"), dayAction(context, WidgetActionReceiver.ACTION_NEXT, 7106));
        if (off != 0) {
            views.setOnClickPendingIntent(Res.id(context, "widget_header"), dayAction(context, WidgetActionReceiver.ACTION_TODAY, 7107));
        }
        boolean quick = SysConfig.bool(context, "widgetQuick");
        views.setViewVisibility(Res.id(context, "widget_mic"), quick ? android.view.View.VISIBLE : android.view.View.GONE);
        views.setOnClickPendingIntent(Res.id(context, "widget_open"), quick ? SmallWidgets.quick(context, "new", 7103) : open);
        if (quick) {
            views.setOnClickPendingIntent(Res.id(context, "widget_mic"), SmallWidgets.quick(context, "voice", 7104));
        }
        views.setOnClickPendingIntent(Res.id(context, "widget_empty"), open);

        manager.updateAppWidget(widgetId, FontViews.done(views));
    }

    private static PendingIntent openApp(Context context) {
        Intent launch = new Intent(context, MainActivity.class);
        launch.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        launch.setAction("com.local.persianplanner.WIDGET_TODAY");
        launch.putExtra("plannerAction", "today");
        return PendingIntent.getActivity(context, 7101, launch,
                PendingIntent.FLAG_UPDATE_CURRENT | immutable());
    }

    private static PendingIntent dayAction(Context context, String action, int code) {
        Intent intent = new Intent(context, WidgetActionReceiver.class);
        intent.setAction(action);
        return PendingIntent.getBroadcast(context, code, intent, PendingIntent.FLAG_UPDATE_CURRENT | immutable());
    }

    private static PendingIntent refreshIntent(Context context) {
        Intent refresh = new Intent(context, WidgetActionReceiver.class);
        refresh.setAction(WidgetActionReceiver.ACTION_REFRESH);
        return PendingIntent.getBroadcast(context, 7102, refresh,
                PendingIntent.FLAG_UPDATE_CURRENT | immutable());
    }

    /** Inexact alarm shortly after midnight so the widget switches to the new day. */
    static void scheduleMidnightRefresh(Context context) {
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarms == null) {
            return;
        }
        Calendar next = Calendar.getInstance();
        next.add(Calendar.DAY_OF_MONTH, 1);
        next.set(Calendar.HOUR_OF_DAY, 0);
        next.set(Calendar.MINUTE, 0);
        next.set(Calendar.SECOND, 30);
        next.set(Calendar.MILLISECOND, 0);
        alarms.set(AlarmManager.RTC, next.getTimeInMillis(), refreshIntent(context));
    }

    private static int immutable() {
        return Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0;
    }

    static String persianDigits(String value) {
        StringBuilder out = new StringBuilder(value.length());
        for (int index = 0; index < value.length(); index++) {
            char c = value.charAt(index);
            out.append(c >= '0' && c <= '9' ? (char) ('۰' + (c - '0')) : c);
        }
        return out.toString();
    }
}
