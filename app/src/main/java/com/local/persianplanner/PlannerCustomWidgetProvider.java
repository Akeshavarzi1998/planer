package com.local.persianplanner;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.os.Bundle;

/** 3.5: see CustomWidget.update. */
public final class PlannerCustomWidgetProvider extends AppWidgetProvider {
    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) {
            CustomWidget.update(context, manager, id);
        }
        PlannerWidgetProvider.scheduleMidnightRefresh(context);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager, int id, Bundle options) {
        CustomWidget.update(context, manager, id);
    }
}
