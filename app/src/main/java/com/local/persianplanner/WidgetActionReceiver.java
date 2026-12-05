package com.local.persianplanner;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Not exported: only the widget's own PendingIntents reach it. */
public final class WidgetActionReceiver extends BroadcastReceiver {
    static final String ACTION_TOGGLE = "com.local.persianplanner.widget.TOGGLE";
    static final String ACTION_REFRESH = "com.local.persianplanner.widget.REFRESH";
    static final String EXTRA_REF = "ref";
    static final String EXTRA_DONE = "done";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (ACTION_TOGGLE.equals(action)) {
            String ref = intent.getStringExtra(EXTRA_REF);
            if (ref != null && ref.length() > 0) {
                boolean done = intent.getBooleanExtra(EXTRA_DONE, true);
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
        PlannerWidgetProvider.refreshAll(context);
    }
}
