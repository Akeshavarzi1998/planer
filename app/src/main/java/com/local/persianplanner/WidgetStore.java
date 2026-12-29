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
        JSONObject entry = pendingFor(context, ref);
        entry.put("done", done);
        putPending(context, entry);
    }

    /** 3.5: "move to today" pressed on an overdue row; a tick that follows keeps the move. */
    static synchronized void addMove(Context context, String ref) throws JSONException {
        JSONObject entry = pendingFor(context, ref);
        entry.put("act", "move");
        putPending(context, entry);
    }

    /** 3.5: one glass more or less on the water widget; the app adds the sum to its own count. */
    static synchronized void addWater(Context context, int delta) throws JSONException {
        String iso = todayIso();
        if (water(context) + delta < 0) {
            return;
        }
        JSONObject entry = pendingFor(context, "w|" + iso);
        entry.put("act", "water");
        entry.put("n", entry.optInt("n", 0) + delta);
        putPending(context, entry);
    }

    private static JSONObject pendingFor(Context context, String ref) throws JSONException {
        JSONArray current = pending(context);
        for (int index = 0; index < current.length(); index++) {
            JSONObject item = current.optJSONObject(index);
            if (item != null && ref.equals(item.optString("ref"))) {
                return item;
            }
        }
        return new JSONObject().put("ref", ref);
    }

    private static void putPending(Context context, JSONObject entry) {
        JSONArray current = pending(context), next = new JSONArray();
        String ref = entry.optString("ref");
        for (int index = 0; index < current.length(); index++) {
            JSONObject item = current.optJSONObject(index);
            if (item != null && !ref.equals(item.optString("ref"))) {
                next.put(item);
            }
        }
        next.put(entry);
        prefs(context).edit().putString(PENDING, next.toString()).apply();
    }

    /** Glasses of water today with the widget's own taps added. */
    static int water(Context context) {
        JSONObject day = today(context);
        int n = day == null ? 0 : day.optInt("water", 0);
        JSONArray list = pending(context);
        for (int i = 0; i < list.length(); i++) {
            JSONObject p = list.optJSONObject(i);
            if (p != null && ("w|" + todayIso()).equals(p.optString("ref"))) {
                n += p.optInt("n", 0);
            }
        }
        return Math.max(0, n);
    }

    /** Today's goal {t, d} with the widget's own tick, or null. */
    static JSONObject goal(Context context) {
        JSONObject day = today(context);
        JSONObject g = day == null || hidden(context) ? null : day.optJSONObject("goal");
        if (g == null || g.optString("t").trim().length() == 0) {
            return null;
        }
        try {
            g = new JSONObject(g.toString());
            JSONArray list = pending(context);
            for (int i = 0; i < list.length(); i++) {
                JSONObject p = list.optJSONObject(i);
                if (p != null && ("g|" + todayIso()).equals(p.optString("ref"))) {
                    g.put("d", p.optBoolean("done"));
                }
            }
        } catch (JSONException ignored) {
            // keep it as it was
        }
        return g;
    }

    /**
     * 3.5: open tasks of past days, oldest first, without the ones already ticked or moved on a widget. The app sends
     * the list; days that passed since the app was last open are added from the mirrored days. A recurring task
     * appears once, with its latest missed day.
     */
    static JSONArray overdue(Context context) {
        JSONArray out = new JSONArray();
        if (hidden(context)) {
            return out;
        }
        JSONObject data = data(context);
        String today = todayIso();
        java.util.LinkedHashMap<String, JSONObject> found = new java.util.LinkedHashMap<String, JSONObject>();
        JSONArray list = data.optJSONArray("overdue");
        for (int i = 0; list != null && i < list.length(); i++) {
            JSONObject x = list.optJSONObject(i);
            if (x != null) {
                found.put(overdueKey(x.optString("ref")), x);
            }
        }
        String synced = data.optString("iso", "");
        JSONArray days = data.optJSONArray("days");
        for (int i = 0; synced.length() > 0 && days != null && i < days.length(); i++) {
            JSONObject day = days.optJSONObject(i);
            String iso = day == null ? "" : day.optString("iso");
            JSONArray items = day == null ? null : day.optJSONArray("items");
            if (items == null || iso.compareTo(synced) < 0 || iso.compareTo(today) >= 0) {
                continue;
            }
            for (int k = 0; k < items.length(); k++) {
                JSONObject x = items.optJSONObject(k);
                if (x == null || x.optBoolean("done") || x.optBoolean("pt")) {
                    continue;
                }
                try {
                    String key = overdueKey(x.optString("ref"));
                    found.remove(key);
                    found.put(key, new JSONObject(x.toString()).put("iso", iso));
                } catch (JSONException ignored) {
                    // skip it
                }
            }
        }
        JSONArray pend = pending(context);
        for (JSONObject x : found.values()) {
            boolean gone = T.daysAgo(x.optString("iso")) > 14;
            for (int p = 0; p < pend.length() && !gone; p++) {
                JSONObject o = pend.optJSONObject(p);
                gone = o != null && x.optString("ref").equals(o.optString("ref")) && (o.optBoolean("done") || "move".equals(o.optString("act")));
            }
            if (!gone) {
                out.put(x);
            }
        }
        return out;
    }

    private static String overdueKey(String ref) {
        return ref.startsWith("r|") && ref.lastIndexOf('|') > 1 ? ref.substring(0, ref.lastIndexOf('|')) : ref;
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
        java.util.Set<String> busy = ProgressFlow.refs(context);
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
                    if (override != null && override.has("done") && ref.equals(override.optString("ref"))) {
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
                if (busy.contains(ref) && !copy.optBoolean("done")) {
                    copy.put("busy", true);
                }
                result.put(copy);
            } catch (JSONException ignored) {
                // skip a malformed item
            }
        }
        if (todayIso().equals(day.optString("iso"))) {
            addMoved(context, overrides, result);
        }
        return result;
    }

    /** Overdue tasks just moved to today on a widget: shown in today's list before the app itself opens. */
    private static void addMoved(Context context, JSONArray pend, JSONArray result) {
        JSONArray list = data(context).optJSONArray("overdue");
        for (int p = 0; p < pend.length(); p++) {
            JSONObject o = pend.optJSONObject(p);
            if (o == null || !"move".equals(o.optString("act"))) {
                continue;
            }
            JSONObject src = null;
            for (int i = 0; list != null && i < list.length() && src == null; i++) {
                JSONObject x = list.optJSONObject(i);
                src = x != null && o.optString("ref").equals(x.optString("ref")) ? x : null;
            }
            JSONArray days = data(context).optJSONArray("days");
            for (int i = 0; days != null && i < days.length() && src == null; i++) {
                JSONObject d = days.optJSONObject(i);
                JSONArray items = d == null ? null : d.optJSONArray("items");
                for (int k = 0; items != null && k < items.length() && src == null; k++) {
                    JSONObject x = items.optJSONObject(k);
                    src = x != null && o.optString("ref").equals(x.optString("ref")) ? x : null;
                }
            }
            if (src == null) {
                continue;
            }
            try {
                JSONObject copy = new JSONObject(src.toString());
                copy.put("done", o.optBoolean("done"));
                copy.put("time", "");
                copy.put("end", "");
                copy.put("min", -1);
                result.put(copy);
            } catch (JSONException ignored) {
                // skip it
            }
        }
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
