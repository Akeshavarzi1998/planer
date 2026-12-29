package com.local.persianplanner;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.os.Bundle;

/** 3.5: see SmallWidgets.updateWater. */
public final class PlannerWaterWidgetProvider extends AppWidgetProvider {
    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) {
            SmallWidgets.updateWater(context, manager, id);
        }
        PlannerWidgetProvider.scheduleMidnightRefresh(context);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager, int id, Bundle options) {
        SmallWidgets.updateWater(context, manager, id);
    }
}
