package com.local.persianplanner;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Buttons and refresh alarm of the persistent notification. Not exported. */
public final class OngoingReceiver extends BroadcastReceiver {
    static final String ACTION_DONE = "com.local.persianplanner.ongoing.DONE";
    static final String ACTION_SKIP = "com.local.persianplanner.ongoing.SKIP";
    static final String ACTION_UNSKIP = "com.local.persianplanner.ongoing.UNSKIP";
    static final String ACTION_REFRESH = "com.local.persianplanner.ongoing.REFRESH";
    static final String ACTION_DISMISSED = "com.local.persianplanner.ongoing.DISMISSED";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        String ref = intent.getStringExtra("ref");
        if (ACTION_DONE.equals(action) && ref != null) {
            WidgetActionReceiver.mark(context, ref, true);
        } else if (ACTION_SKIP.equals(action) && ref != null) {
            OngoingNotifier.skip(context, ref);
        } else if (ACTION_UNSKIP.equals(action)) {
            OngoingNotifier.clearSkips(context);
        } else if (ACTION_DISMISSED.equals(action)) {
            OngoingNotifier.dismissedToday(context);
            return;
        }
        PlannerWidgetProvider.refreshAll(context);
    }
}
