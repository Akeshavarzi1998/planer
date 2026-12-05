package com.local.persianplanner;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public final class NotificationStore {
    private static final String PREFS = "planner_native_notifications";
    private static final String RECORDS = "pending_records";

    private NotificationStore() {
    }

    public static final class Record {
        public final int id;
        public final String title;
        public final String body;
        public final String channelId;
        public final String sound;
        public final long triggerAt;

        public Record(int id, String title, String body, String channelId, String sound, long triggerAt) {
            this.id = id;
            this.title = title;
            this.body = body;
            this.channelId = channelId;
            this.sound = sound;
            this.triggerAt = triggerAt;
        }

        JSONObject toJson() throws JSONException {
            JSONObject result = new JSONObject();
            result.put("id", id);
            result.put("title", title);
            result.put("body", body);
            result.put("channelId", channelId);
            result.put("sound", sound);
            result.put("triggerAt", triggerAt);
            return result;
        }

        static Record fromJson(JSONObject object) throws JSONException {
            return new Record(
                    object.getInt("id"),
                    object.optString("title", "برنامه‌ریز"),
                    object.optString("body", ""),
                    object.optString("channelId", NotificationPublisher.DEFAULT_CHANNEL_ID),
                    object.optString("sound", "default"),
                    object.getLong("triggerAt")
            );
        }
    }

    public static synchronized void put(Context context, Record record) {
        JSONObject records = read(context);
        try {
            records.put(String.valueOf(record.id), record.toJson());
        } catch (JSONException error) {
            throw new IllegalArgumentException("Unable to store notification " + record.id, error);
        }
        write(context, records);
    }

    public static synchronized void remove(Context context, int id) {
        JSONObject records = read(context);
        records.remove(String.valueOf(id));
        write(context, records);
    }

    public static synchronized List<Record> all(Context context) {
        JSONObject records = read(context);
        JSONArray names = records.names();
        List<Record> result = new ArrayList<Record>();
        if (names == null) {
            return result;
        }

        for (int index = 0; index < names.length(); index++) {
            try {
                String name = names.getString(index);
                result.add(Record.fromJson(records.getJSONObject(name)));
            } catch (JSONException ignored) {
                // Ignore only the malformed record; valid reminders remain available.
            }
        }
        return result;
    }

    public static synchronized JSONObject pendingJson(Context context) throws JSONException {
        JSONArray notifications = new JSONArray();
        for (Record record : all(context)) {
            JSONObject item = new JSONObject();
            item.put("id", record.id);
            item.put("title", record.title);
            item.put("body", record.body);
            item.put("channelId", record.channelId);
            item.put("sound", record.sound);
            JSONObject schedule = new JSONObject();
            schedule.put("at", record.triggerAt);
            item.put("schedule", schedule);
            notifications.put(item);
        }
        JSONObject result = new JSONObject();
        result.put("notifications", notifications);
        return result;
    }

    private static JSONObject read(Context context) {
        SharedPreferences preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String raw = preferences.getString(RECORDS, "{}");
        try {
            return new JSONObject(raw == null ? "{}" : raw);
        } catch (JSONException ignored) {
            return new JSONObject();
        }
    }

    private static void write(Context context, JSONObject records) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(RECORDS, records.toString())
                .commit();
    }
}
