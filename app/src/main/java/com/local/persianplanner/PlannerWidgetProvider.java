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
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager, int id, android.os.Bundle options) {
        update(context, manager, id);
    }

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
        T.direction(context, views, "widget_root");
        // 3.5: the title is made here, in the app's language, not taken from the page
        String title = day != null && day.optString("iso").length() > 0 ? T.dayTitle(context, day.optString("iso")) : T.t(context, "کارهای امروز");
        if (off != 0 && day != null) {
            title = title + (off == -1 ? " (" + T.t(context, "دیروز") + ")" : off == 1 ? " (" + T.t(context, "فردا") + ")" : "");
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
                items.length() == 0 ? "" : T.t(context, "{0} از {1}", done, items.length()));

        String empty;
        if (hidden) {
            empty = T.t(context, "رمز برنامه فعال است. برای دیدن کارها، برنامه را باز کنید.");
        } else if (!WidgetStore.hasData(context) || day == null) {
            empty = T.t(context, "برای نمایش کارها، یک بار برنامه را باز کنید.");
        } else {
            empty = T.t(context, off == 0 ? "برای امروز کاری ثبت نشده." : "برای این روز کاری ثبت نشده.");
        }
        views.setTextViewText(Res.id(context, "widget_empty"), empty);
        // 3.3.3: the empty line shows only when the list really is empty (a drawn-font twin used to stay on top of the tasks)
        boolean showEmpty = hidden || (items.length() == 0 && !(off == 0 && SysConfig.bool(context, "widgetOverdue") && WidgetStore.overdue(context).length() > 0));
        views.setViewVisibility(Res.id(context, "widget_empty"), showEmpty ? android.view.View.VISIBLE : android.view.View.GONE);
        // 3.3.3: every task of the day done → a short "well done" line under the header
        boolean allDone = !hidden && items.length() > 0 && done == items.length() && SysConfig.bool(context, "widgetDoneMsg");
        views.setTextViewText(Res.id(context, "widget_done"), allDone
                ? (off == 0 ? "🎉 " + T.t(context, "کارهای امروز با موفقیت انجام شد") : "✓ " + T.t(context, off < 0 ? "کارهای این روز انجام شد" : "کارهای این روز از قبل انجام شده"))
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
        PendingIntent tap;
        if (off == 0 && SysConfig.bool(context, "widgetOverdue") && WidgetActionReceiver.lateOpen(context)) {
            Intent open = new Intent(context, WidgetTapActivity.class);
            open.setAction(WidgetActionReceiver.ACTION_TOGGLE);
            open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_MULTIPLE_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION);
            tap = PendingIntent.getActivity(context, 7110, open, PendingIntent.FLAG_UPDATE_CURRENT | mutable);
        } else {
            tap = PendingIntent.getBroadcast(context, 7100, toggle, PendingIntent.FLAG_UPDATE_CURRENT | mutable);
        }
        views.setPendingIntentTemplate(Res.id(context, "widget_list"), tap);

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
        // in English and Russian the earlier day is on the left, so the arrows change places
        boolean rtl = T.rtl(context);
        views.setImageViewResource(Res.id(context, "widget_prev"), Res.drawable(context, rtl ? "wq_chev_prev" : "wq_chev_next"));
        views.setImageViewResource(Res.id(context, "widget_next"), Res.drawable(context, rtl ? "wq_chev_next" : "wq_chev_prev"));
        views.setContentDescription(Res.id(context, "widget_prev"), T.t(context, "روز قبل"));
        views.setContentDescription(Res.id(context, "widget_next"), T.t(context, "روز بعد"));
        views.setContentDescription(Res.id(context, "widget_mic"), T.t(context, "ثبت با صدا"));
        views.setContentDescription(Res.id(context, "widget_open"), T.t(context, "ثبت سریع"));
        views.setContentDescription(Res.id(context, "widget_gear"), T.t(context, "تنظیمات ابزارک"));
        views.setOnClickPendingIntent(Res.id(context, "widget_prev"), dayAction(context, WidgetActionReceiver.ACTION_PREV, 7105));
        views.setOnClickPendingIntent(Res.id(context, "widget_next"), dayAction(context, WidgetActionReceiver.ACTION_NEXT, 7106));
        if (off != 0) {
            views.setOnClickPendingIntent(Res.id(context, "widget_header"), dayAction(context, WidgetActionReceiver.ACTION_TODAY, 7107));
        }
        boolean quick = SysConfig.bool(context, "widgetQuick");
        // a narrow widget keeps room for its title: first the microphone goes, then the gear
        int width = SmallWidgets.minWidth(manager, widgetId);
        views.setViewVisibility(Res.id(context, "widget_gear"), SysConfig.bool(context, "widgetGear") && (width == 0 || width >= 230) ? android.view.View.VISIBLE : android.view.View.GONE);
        views.setOnClickPendingIntent(Res.id(context, "widget_gear"), SmallWidgets.quick(context, "wset", 7108));
        views.setViewVisibility(Res.id(context, "widget_mic"), quick && (width == 0 || width >= 300) ? android.view.View.VISIBLE : android.view.View.GONE);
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

    /** 3.5: one more refresh later today (minutes after midnight), so the prayer widget moves on in time. */
    static void scheduleRefresh(Context context, int minutes) {
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarms == null || minutes >= 1440) {
            return;
        }
        Calendar at = Calendar.getInstance();
        at.set(Calendar.HOUR_OF_DAY, minutes / 60);
        at.set(Calendar.MINUTE, minutes % 60);
        at.set(Calendar.SECOND, 0);
        alarms.set(AlarmManager.RTC, at.getTimeInMillis(), dayAction(context, WidgetActionReceiver.ACTION_REFRESH, 7109));
    }

    private static int immutable() {
        return Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0;
    }
}
