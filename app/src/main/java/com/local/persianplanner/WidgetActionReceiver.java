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
    static final String ACTION_WATER = "com.local.persianplanner.widget.WATER";
    /** What a tap inside the task list means: nothing (tick), "move" an overdue task to today, "when" pick its day and time in the app, "fold" the overdue section. */
    static final String EXTRA_ACT = "act";
    static final String EXTRA_REF = "ref";
    static final String EXTRA_DONE = "done";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (ACTION_TOGGLE.equals(action)) {
            handle(context, intent);
            return;
        }
        if (ACTION_PREV.equals(action) || ACTION_NEXT.equals(action)) {
            int off = WidgetStore.viewOffset(context) + (ACTION_PREV.equals(action) ? -1 : 1);
            if (WidgetStore.hasOffset(context, off)) {
                WidgetStore.setViewOffset(context, off);
            }
        } else if (ACTION_WATER.equals(action)) {
            try {
                WidgetStore.addWater(context, intent.getIntExtra("n", 1));
            } catch (org.json.JSONException ignored) {
                // nothing was counted
            }
        } else if (ACTION_TODAY.equals(action)) {
            WidgetStore.setViewOffset(context, 0);
        }
        PlannerWidgetProvider.refreshAll(context);
    }

    /** A tap on a row of the task list; it comes as a broadcast, or through WidgetTapActivity while the overdue section is open. */
    static void handle(Context context, Intent intent) {
        String ref = intent.getStringExtra(EXTRA_REF), act = intent.getStringExtra(EXTRA_ACT);
        if ("none".equals(act)) {
            return;
        }
        if ("fold".equals(act)) {
            try {
                SysConfig.merge(context, new org.json.JSONObject().put("widgetLateOpen", lateOpen(context) ? "" : WidgetStore.todayIso()));
            } catch (org.json.JSONException ignored) {
                // constant key
            }
        } else if ("when".equals(act) && ref != null) {
            Intent open = new Intent(context, MainActivity.class);
            open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            open.setAction("com.local.persianplanner.WIDGET_WHEN");
            open.putExtra("plannerAction", "when:" + ref);
            context.startActivity(open);
            return;
        } else if ("move".equals(act) && ref != null) {
            try {
                WidgetStore.addMove(context, ref);
            } catch (org.json.JSONException ignored) {
                // the task simply stays where it was
            }
        } else if (ref != null && ref.length() > 0) {
            mark(context, ref, intent.getBooleanExtra(EXTRA_DONE, true));
        }
        PlannerWidgetProvider.refreshAll(context);
    }

    /** The overdue section starts folded every day. */
    static boolean lateOpen(Context context) {
        return WidgetStore.todayIso().equals(SysConfig.get(context).optString("widgetLateOpen", ""));
    }

    /** Queues a tick for the app and cancels the finished task's reminder. */
    static void mark(Context context, String ref, boolean done) {
        try {
            WidgetStore.addPending(context, ref, done);
        } catch (Exception ignored) {
            return;
        }
        if (done) {
            ProgressFlow.finish(context, ref);
        }
        if (done && (ref.startsWith("t|") || ref.startsWith("r|") || ref.startsWith("u|"))) {
            // a finished task no longer needs its reminder; the app reschedules on next open
            int id = WidgetStore.reminderId(ref);
            AlarmScheduler.cancel(context, id);
            NotificationStore.remove(context, id);
        }
    }
}
