package com.local.persianplanner;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.os.Bundle;

/** 3.5: see SmallWidgets.updatePrayer. */
public final class PlannerPrayerWidgetProvider extends AppWidgetProvider {
    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) {
            SmallWidgets.updatePrayer(context, manager, id);
        }
        PlannerWidgetProvider.scheduleMidnightRefresh(context);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager, int id, Bundle options) {
        SmallWidgets.updatePrayer(context, manager, id);
    }
}
