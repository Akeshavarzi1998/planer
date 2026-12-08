package com.local.persianplanner;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Not exported: only the widget's own PendingIntents reach it. */
public final class WidgetActionReceiver extends BroadcastReceiver {
    static final String ACTION_TOGGLE = "com.local.persianplanner.widget.TOGGLE";
    static final String ACTION_REFRESH = "com.local.persianplanner.widget.REFRESH";
    static final String ACTION_PREV = "com.local.persianplanner.widget.PREV";
    static final String ACTION_NEXT = "com.local.persianplanner.widget.NEXT";
    static final String ACTION_TODAY = "com.local.persianplanner.widget.TODAY";
    static final String EXTRA_REF = "ref";
    static final String EXTRA_DONE = "done";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (ACTION_TOGGLE.equals(action)) {
            String ref = intent.getStringExtra(EXTRA_REF);
            if (ref != null && ref.length() > 0) {
                mark(context, ref, intent.getBooleanExtra(EXTRA_DONE, true));
            }
        } else if (ACTION_PREV.equals(action) || ACTION_NEXT.equals(action)) {
            int off = WidgetStore.viewOffset(context) + (ACTION_PREV.equals(action) ? -1 : 1);
            if (WidgetStore.hasOffset(context, off)) {
                WidgetStore.setViewOffset(context, off);
            }
        } else if (ACTION_TODAY.equals(action)) {
            WidgetStore.setViewOffset(context, 0);
        }
        PlannerWidgetProvider.refreshAll(context);
    }

    /** Queues a tick for the app and cancels the finished task's reminder. */
    static void mark(Context context, String ref, boolean done) {
        try {
            WidgetStore.addPending(context, ref, done);
        } catch (Exception ignored) {
            return;
        }
        if (done && (ref.startsWith("t|") || ref.startsWith("r|"))) {
            // a finished task no longer needs its reminder; the app reschedules on next open
            int id = WidgetStore.reminderId(ref);
            AlarmScheduler.cancel(context, id);
            NotificationStore.remove(context, id);
        }
    }
}
