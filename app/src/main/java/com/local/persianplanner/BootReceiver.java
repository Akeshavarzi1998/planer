package com.local.persianplanner;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public final class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        long now = System.currentTimeMillis();
        for (NotificationStore.Record record : NotificationStore.all(context)) {
            if (record.triggerAt > now) {
                AlarmScheduler.schedule(context, record);
            } else {
                NotificationStore.remove(context, record.id);
            }
        }
        try {
            ProgressFlow.restore(context);
            PlannerWidgetProvider.refreshAll(context);
        } catch (RuntimeException ignored) {
            // widgets refresh again when the app opens
        }
    }
}
