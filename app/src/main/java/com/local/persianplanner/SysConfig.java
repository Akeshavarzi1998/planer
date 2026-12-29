package com.local.persianplanner;

import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Iterator;

/** Settings for what the app shows outside itself: persistent notification, quick tiles, widgets. */
final class SysConfig {
    private static final String PREFS = "planner_system";
    private static final String KEY = "cfg";

    private SysConfig() {
    }

    static JSONObject defaults() {
        JSONObject d = new JSONObject();
        try {
            d.put("lang", "fa");           // 3.5: the app's language, for widgets, notifications and tiles
            d.put("widgetOverdue", true);  // 3.5: overdue tasks on top of the list widget
            d.put("widgetLateOpen", "");  // the day (ISO) that section was unfolded on; folded again the next day
            d.put("widgetDonePos", "last");// 3.5: ticked tasks: last | hide | stay
            d.put("widgetGear", true);     // 3.5: gear on the list widget, opens its settings
            d.put("flow", true);           // 3.5: "I started" button and the "in progress" notification
            d.put("cw", "");               // 3.5: the widget the user designed (JSON, see CustomWidget)
            d.put("ongoing", false);       // persistent "today" notification
            d.put("ongoingLock", true);    // its content is visible on the lock screen
            d.put("ongoingDates", true);   // Gregorian, Hijri and the day's occasion in the notification
            d.put("occIr", true);
            d.put("occRel", true);
            d.put("occW", true);
            d.put("hijriAdj", 0);
            d.put("ongoingMonth", "name");  // month under the day number: name, num or none
            d.put("ongoingDateIcon", true);// status-bar icon shows today's day number
            d.put("ongoingList", true);    // expanded view lists the next tasks
            d.put("ongoingSkip", true);    // "skip" button
            d.put("ongoingDone", true);    // "done" button
            d.put("tileDate", true);       // quick-settings tile with today's date
            d.put("tileToday", true);      // quick-settings tile with today's open tasks
            d.put("widgetTheme", "light"); // light | dark
            d.put("widgetFont", "system"); // system | vazirmatn | sahel | samim | shabnam
            d.put("widgetTextScale", 1.0); // 0.85 | 1 | 1.15 | 1.3
            d.put("widgetSubs", true); // show each task's checklist in the list widget
            d.put("widgetGreg", true);     // date widgets also show the Gregorian date
            d.put("widgetCheck", true);    // "today at a glance" widget shows a ✓ button
            d.put("widgetQuick", true);    // widgets show "quick add" and "add by voice" buttons
            d.put("widgetDays", true);     // 3.3.3: arrows in the list widget to see other days
            d.put("widgetDoneMsg", true);
            d.put("widgetGroups", true);   // 3.3.4: list widget split into «کار با زمان مشخص» / «کار بدون زمان مشخص»  // 3.3.3: "all of today's tasks are done" line in the list widget
        } catch (JSONException ignored) {
            // constant keys
        }
        return d;
    }

    static synchronized JSONObject get(Context context) {
        JSONObject result = defaults();
        try {
            JSONObject saved = new JSONObject(prefs(context).getString(KEY, "{}"));
            Iterator<String> keys = saved.keys();
            while (keys.hasNext()) {
                String k = keys.next();
                if (result.has(k)) {
                    result.put(k, saved.get(k));
                }
            }
        } catch (JSONException ignored) {
            // fall back to defaults
        }
        return result;
    }

    /** Merges a patch of known keys and returns the full config. */
    static synchronized JSONObject merge(Context context, JSONObject patch) throws JSONException {
        JSONObject current = get(context);
        Iterator<String> keys = patch.keys();
        while (keys.hasNext()) {
            String k = keys.next();
            if (current.has(k)) {
                current.put(k, patch.get(k));
            }
        }
        prefs(context).edit().putString(KEY, current.toString()).apply();
        applyTiles(context, current);
        return current;
    }

    static boolean bool(Context context, String key) {
        return get(context).optBoolean(key, defaults().optBoolean(key));
    }

    static boolean dark(Context context) {
        return "dark".equals(get(context).optString("widgetTheme"));
    }

    /** A tile that is turned off is removed from the phone's tile list by disabling its service. */
    static void applyTiles(Context context, JSONObject cfg) {
        if (android.os.Build.VERSION.SDK_INT < 24) {
            return;
        }
        setEnabled(context, DateTileService.class, cfg.optBoolean("tileDate", true));
        setEnabled(context, TodayTileService.class, cfg.optBoolean("tileToday", true));
    }

    private static void setEnabled(Context context, Class<?> type, boolean on) {
        PackageManager pm = context.getPackageManager();
        pm.setComponentEnabledSetting(new ComponentName(context, type),
                on ? PackageManager.COMPONENT_ENABLED_STATE_DEFAULT : PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP);
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
