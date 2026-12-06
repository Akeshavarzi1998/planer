package com.local.persianplanner;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;

public final class PlannerGlanceWidgetProvider extends AppWidgetProvider {
    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] appWidgetIds) {
        for (int id : appWidgetIds) {
            SmallWidgets.updateGlance(context, manager, id);
        }
        PlannerWidgetProvider.scheduleMidnightRefresh(context);
    }
}
