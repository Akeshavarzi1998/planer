package com.local.persianplanner;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Calendar;
import java.util.Locale;

/**
 * Home-screen widget storage. The web app owns the real data (localStorage); it mirrors the
 * next few days into "data". Ticks made on the widget are queued in "pending" until the app
 * is opened again and applies them to its own data.
 */
final class WidgetStore {
    private static final String PREFS = "planner_widget";
    private static final String DATA = "data";
    private static final String PENDING = "pending";

    private WidgetStore() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static synchronized void saveData(Context context, String raw) throws JSONException {
        JSONObject parsed = new JSONObject(raw);
        prefs(context).edit().putString(DATA, parsed.toString()).apply();
    }

    static synchronized JSONObject data(Context context) {
        try {
            return new JSONObject(prefs(context).getString(DATA, "{}"));
        } catch (JSONException ignored) {
            return new JSONObject();
        }
    }

    static synchronized JSONArray pending(Context context) {
        try {
            return new JSONArray(prefs(context).getString(PENDING, "[]"));
        } catch (JSONException ignored) {
            return new JSONArray();
        }
    }

    static synchronized void addPending(Context context, String ref, boolean done) throws JSONException {
        JSONArray current = pending(context);
        JSONArray next = new JSONArray();
        for (int index = 0; index < current.length(); index++) {
            JSONObject item = current.optJSONObject(index);
            if (item != null && !ref.equals(item.optString("ref"))) {
                next.put(item);
            }
        }
        JSONObject entry = new JSONObject();
        entry.put("ref", ref);
        entry.put("done", done);
        next.put(entry);
        prefs(context).edit().putString(PENDING, next.toString()).apply();
    }

    static synchronized String takePending(Context context) throws JSONException {
        JSONArray current = pending(context);
        prefs(context).edit().putString(PENDING, "[]").apply();
        JSONObject result = new JSONObject();
        result.put("pending", current);
        return result.toString();
    }

    static String todayIso() {
        Calendar now = Calendar.getInstance();
        return String.format(Locale.US, "%04d-%02d-%02d",
                now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1, now.get(Calendar.DAY_OF_MONTH));
    }

    /** Today's entry from the mirrored data, or null when the app has not synced that day. */
    static JSONObject today(Context context) {
        JSONArray days = data(context).optJSONArray("days");
        if (days == null) {
            return null;
        }
        String iso = todayIso();
        for (int index = 0; index < days.length(); index++) {
            JSONObject day = days.optJSONObject(index);
            if (day != null && iso.equals(day.optString("iso"))) {
                return day;
            }
        }
        return null;
    }

    static boolean hidden(Context context) {
        return data(context).optBoolean("hidden", false);
    }

    static boolean hasData(Context context) {
        return data(context).has("days");
    }

    /** Today's items with not-yet-applied widget ticks laid over them. */
    static JSONArray todayItems(Context context) {
        JSONArray result = new JSONArray();
        JSONObject day = today(context);
        if (day == null || hidden(context)) {
            return result;
        }
        JSONArray items = day.optJSONArray("items");
        if (items == null) {
            return result;
        }
        JSONArray overrides = pending(context);
        for (int index = 0; index < items.length(); index++) {
            JSONObject item = items.optJSONObject(index);
            if (item == null) {
                continue;
            }
            try {
                JSONObject copy = new JSONObject(item.toString());
                String ref = copy.optString("ref");
                for (int p = 0; p < overrides.length(); p++) {
                    JSONObject override = overrides.optJSONObject(p);
                    if (override != null && ref.equals(override.optString("ref"))) {
                        copy.put("done", override.optBoolean("done"));
                    }
                }
                result.put(copy);
            } catch (JSONException ignored) {
                // skip a malformed item
            }
        }
        return result;
    }

    /** Same id the web app gives a reminder (djb2 hash), so a widget tick can cancel it. */
    static int reminderId(String key) {
        long hash = 5381;
        for (int index = 0; index < key.length(); index++) {
            hash = ((hash << 5) + hash + key.charAt(index)) & 0xFFFFFFFFL;
        }
        return (int) (hash % 1800000000L) + 1;
    }
}
