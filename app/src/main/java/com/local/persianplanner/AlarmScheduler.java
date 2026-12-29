package com.local.persianplanner;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public final class AlarmScheduler {
    private static final String ACTION_PREFIX = "com.local.persianplanner.REMINDER.";

    private AlarmScheduler() {
    }

    public static void schedule(Context context, NotificationStore.Record record) {
        AlarmManager manager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (manager == null) {
            throw new IllegalStateException("AlarmManager is unavailable");
        }

        PendingIntent operation = pendingIntent(context, record, PendingIntent.FLAG_UPDATE_CURRENT);
        long triggerAt = Math.max(record.triggerAt, System.currentTimeMillis() + 100L);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()) {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, operation);
            } else {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, operation);
            }
        } else {
            manager.setExact(AlarmManager.RTC_WAKEUP, triggerAt, operation);
        }
    }

    public static void cancel(Context context, int id) {
        AlarmManager manager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (manager == null) {
            return;
        }

        Intent intent = new Intent(context, AlarmReceiver.class);
        intent.setAction(ACTION_PREFIX + id);
        int flags = PendingIntent.FLAG_NO_CREATE | immutableFlag();
        PendingIntent operation = PendingIntent.getBroadcast(context, id, intent, flags);
        if (operation != null) {
            manager.cancel(operation);
            operation.cancel();
        }
    }

    private static PendingIntent pendingIntent(
            Context context,
            NotificationStore.Record record,
            int baseFlags
    ) {
        Intent intent = new Intent(context, AlarmReceiver.class);
        intent.setAction(ACTION_PREFIX + record.id);
        intent.putExtra("id", record.id);
        intent.putExtra("title", record.title);
        intent.putExtra("body", record.body);
        intent.putExtra("channelId", record.channelId);
        intent.putExtra("sound", record.sound);
        intent.putExtra("extra", record.extra);
        return PendingIntent.getBroadcast(context, record.id, intent, baseFlags | immutableFlag());
    }

    private static int immutableFlag() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? PendingIntent.FLAG_IMMUTABLE : 0;
    }
}
