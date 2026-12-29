package com.local.persianplanner;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.widget.RemoteViews;

import org.json.JSONArray;
import org.json.JSONObject;

/** Small widget: today's progress percentage and streak. */
public final class PlannerProgressWidgetProvider extends AppWidgetProvider {
    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] appWidgetIds) {
        for (int id : appWidgetIds) {
            update(context, manager, id);
        }
    }

    static void refreshAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        if (manager == null) {
            return;
        }
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, PlannerProgressWidgetProvider.class));
        if (ids == null) {
            return;
        }
        for (int id : ids) {
            update(context, manager, id);
        }
    }

    private static void update(Context context, AppWidgetManager manager, int widgetId) {
        RemoteViews views = new FontViews(context, "widget_progress");
        T.direction(context, views, "progress_root");
        views.setTextViewText(Res.id(context, "progress_title"), T.t(context, "پیشرفت امروز"));
        JSONArray items = WidgetStore.todayItems(context);
        int done = 0;
        for (int index = 0; index < items.length(); index++) {
            JSONObject item = items.optJSONObject(index);
            if (item != null && item.optBoolean("done")) {
                done++;
            }
        }
        int total = items.length();
        int pct = total == 0 ? 0 : Math.round(done * 100f / total);
        boolean hidden = WidgetStore.hidden(context);
        views.setTextViewText(Res.id(context, "progress_pct"),
                hidden ? "🔒" : T.n(context, pct) + ("fa".equals(T.lang(context)) || "ar".equals(T.lang(context)) ? "٪" : "%"));
        String sub;
        if (hidden) {
            sub = T.t(context, "رمز فعال است");
        } else if (total == 0) {
            sub = T.t(context, "امروز کاری نیست");
        } else {
            sub = T.t(context, "{0} از {1} کار", done, total);
        }
        int streak = WidgetStore.data(context).optInt("streak", 0);
        if (!hidden && streak > 0) {
            sub = sub + "  🔥" + T.n(context, streak);
        }
        views.setTextViewText(Res.id(context, "progress_sub"), sub);
        views.setProgressBar(Res.id(context, "progress_bar"), 100, hidden ? 0 : pct, false);

        SmallWidgets.Palette palette = new SmallWidgets.Palette(SysConfig.dark(context));
        views.setInt(Res.id(context, "progress_root"), "setBackgroundResource",
                Res.drawable(context, SysConfig.dark(context) ? "widget_bg_dark" : "widget_bg"));
        views.setTextColor(Res.id(context, "progress_title"), palette.muted);
        views.setTextColor(Res.id(context, "progress_pct"), palette.accent);
        views.setTextColor(Res.id(context, "progress_sub"), palette.text);

        Intent launch = new Intent(context, MainActivity.class);
        launch.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        launch.setAction("com.local.persianplanner.WIDGET_TODAY");
        launch.putExtra("plannerAction", "today");
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        views.setOnClickPendingIntent(Res.id(context, "progress_root"),
                PendingIntent.getActivity(context, 7201, launch, flags));
        manager.updateAppWidget(widgetId, FontViews.done(views));
    }
}
