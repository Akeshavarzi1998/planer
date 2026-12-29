package com.local.persianplanner;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** 3.5: buttons and end-of-time alarm of a task in progress. Not exported. */
public final class ProgressReceiver extends BroadcastReceiver {
    static final String ACTION_END = "com.local.persianplanner.progress.END";
    static final String ACTION_DONE = "com.local.persianplanner.progress.DONE";
    static final String ACTION_KEEP = "com.local.persianplanner.progress.KEEP";
    static final String ACTION_STOP = "com.local.persianplanner.progress.STOP";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction(), ref = intent.getStringExtra("ref");
        if (ref == null || ref.length() == 0) {
            return;
        }
        if (ACTION_END.equals(action)) {
            ProgressFlow.ask(context, ref);
            return;
        }
        if (ACTION_KEEP.equals(action)) {
            ProgressFlow.keep(context, ref);
        } else if (ACTION_STOP.equals(action)) {
            ProgressFlow.finish(context, ref);
        } else if (ACTION_DONE.equals(action)) {
            WidgetActionReceiver.mark(context, ref, true);   // also ends "in progress"
        }
        PlannerWidgetProvider.refreshAll(context);
    }
}
