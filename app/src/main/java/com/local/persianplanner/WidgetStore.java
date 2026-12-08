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

    private static final String VIEW_OFF = "viewOff";
    private static final String VIEW_AT = "viewAt";

    /** 3.3.3: how many days the list widget is moved from today (0 = today); resets on a new day. */
    static synchronized int viewOffset(Context context) {
        SharedPreferences p = prefs(context);
        if (!todayIso().equals(p.getString(VIEW_AT, ""))) {
            return 0;
        }
        return p.getInt(VIEW_OFF, 0);
    }

    static synchronized void setViewOffset(Context context, int off) {
        prefs(context).edit().putInt(VIEW_OFF, off).putString(VIEW_AT, todayIso()).apply();
    }

    /** The mirrored day the list widget shows (today moved by the offset), or null. */
    static JSONObject viewDay(Context context) {
        int off = viewOffset(context);
        if (off == 0) {
            return today(context);
        }
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, off);
        return day(context, iso(cal));
    }

    /** True when a day that far from today is in the mirrored data. */
    static boolean hasOffset(Context context, int off) {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, off);
        return day(context, iso(cal)) != null;
    }

    static JSONArray viewItems(Context context) {
        return itemsOf(context, viewDay(context));
    }

    /** Today's items with not-yet-applied widget ticks laid over them. */
    static JSONArray todayItems(Context context) {
        return itemsOf(context, today(context));
    }

    /** Mirrored day by ISO date, or null. */
    static JSONObject day(Context context, String iso) {
        JSONArray days = data(context).optJSONArray("days");
        if (days == null) {
            return null;
        }
        for (int index = 0; index < days.length(); index++) {
            JSONObject day = days.optJSONObject(index);
            if (day != null && iso.equals(day.optString("iso"))) {
                return day;
            }
        }
        return null;
    }

    static String iso(Calendar cal) {
        return String.format(Locale.US, "%04d-%02d-%02d",
                cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH));
    }

    /** Minutes after midnight of a timed item, or -1 when it has no time. */
    static int minutes(JSONObject item) {
        if (item.has("min")) {
            return item.optInt("min", -1);
        }
        String time = item.optString("time", "");
        if (time.length() == 0) {
            return -1;
        }
        StringBuilder latin = new StringBuilder();
        for (int index = 0; index < time.length(); index++) {
            char c = time.charAt(index);
            if (c >= '۰' && c <= '۹') {
                latin.append((char) ('0' + (c - '۰')));
            } else {
                latin.append(c);
            }
        }
        String[] parts = latin.toString().split(":");
        try {
            return Integer.parseInt(parts[0].trim()) * 60 + (parts.length > 1 ? Integer.parseInt(parts[1].trim()) : 0);
        } catch (NumberFormatException ignored) {
            return -1;
        }
    }

    static int nowMinutes() {
        Calendar now = Calendar.getInstance();
        return now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
    }

    static final int KIND_NOW = 1;
    static final int KIND_NEXT = 2;
    static final int KIND_UNTIMED = 3;
    static final int KIND_LATE = 4;

    /** Kind of an item picked by {@link #pick}: now, next, untimed or late. */
    static int kindOf(JSONObject item) {
        int min = minutes(item);
        if (min < 0) {
            return KIND_UNTIMED;
        }
        int now = nowMinutes();
        if (min > now) {
            return KIND_NEXT;
        }
        return min + 30 >= now ? KIND_NOW : KIND_LATE;
    }

    /**
     * The open task to show first: a timed one that is due now or next, else one without a set time,
     * else the latest one whose time has passed. Refs in skip are left out.
     */
    static JSONObject pick(JSONArray items, java.util.Set<String> skip) {
        int now = nowMinutes();
        JSONObject next = null, untimed = null, late = null;
        int nextMin = Integer.MAX_VALUE, lateMin = -1;
        for (int index = 0; index < items.length(); index++) {
            JSONObject item = items.optJSONObject(index);
            if (item == null || item.optBoolean("done") || (skip != null && skip.contains(item.optString("ref")))) {
                continue;
            }
            int min = minutes(item);
            if (min < 0) {
                if (untimed == null) {
                    untimed = item;
                }
            } else if (min + 30 >= now) {
                if (min < nextMin) {
                    nextMin = min;
                    next = item;
                }
            } else if (min > lateMin) {
                lateMin = min;
                late = item;
            }
        }
        if (next != null) {
            return next;
        }
        return untimed != null ? untimed : late;
    }

    static int doneCount(JSONArray items) {
        int done = 0;
        for (int index = 0; index < items.length(); index++) {
            JSONObject item = items.optJSONObject(index);
            if (item != null && item.optBoolean("done")) {
                done++;
            }
        }
        return done;
    }

    /** Items of any mirrored day with not-yet-applied widget ticks laid over them. */
    static JSONArray itemsOf(Context context, JSONObject day) {
        JSONArray result = new JSONArray();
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
                    // a checklist item ticked on the widget: c|<ref>#<item id>
                    String oref = override == null ? "" : override.optString("ref");
                    if (oref.startsWith("c|" + ref + "#")) {
                        String sid = oref.substring(ref.length() + 3);
                        JSONArray subs = copy.optJSONArray("sub");
                        for (int k = 0; subs != null && k < subs.length(); k++) {
                            JSONObject one = subs.optJSONObject(k);
                            if (one != null && sid.equals(one.optString("i"))) {
                                one.put("d", override.optBoolean("done"));
                            }
                        }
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
