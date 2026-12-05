package com.local.persianplanner;

import android.Manifest;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

public final class LocalNotificationsBridge {
    private final MainActivity activity;
    private final WebView webView;

    public LocalNotificationsBridge(MainActivity activity, WebView webView) {
        this.activity = activity;
        this.webView = webView;
    }

    @JavascriptInterface
    public String checkPermissionsJson() {
        String display = "granted";
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && activity.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            display = "denied";
        }
        JSONObject result = new JSONObject();
        try {
            result.put("display", display);
            result.put("exactAlarm", activity.exactAlarmStatus());
        } catch (JSONException impossible) {
            return "{\"display\":\"denied\",\"exactAlarm\":\"denied\"}";
        }
        return result.toString();
    }

    @JavascriptInterface
    public void requestNotificationsPermission(String callbackId) {
        activity.requestNotificationAccess(callbackId);
    }

    public void resolvePermission(
            final String callbackId,
            final String display,
            final String exactAlarm
    ) {
        final String script = "window.__PlannerNativePermissionResult("
                + JSONObject.quote(callbackId) + ","
                + JSONObject.quote(display) + ","
                + JSONObject.quote(exactAlarm) + ");";
        webView.post(new Runnable() {
            @Override
            public void run() {
                webView.evaluateJavascript(script, null);
            }
        });
    }

    @JavascriptInterface
    public String createChannelJson(String raw) {
        try {
            JSONObject options = new JSONObject(raw);
            String id = options.optString("id", NotificationPublisher.DEFAULT_CHANNEL_ID);
            String name = options.optString("name", NotificationPublisher.DEFAULT_CHANNEL_NAME);
            String description = options.optString(
                    "description",
                    NotificationPublisher.DEFAULT_CHANNEL_DESCRIPTION
            );
            int requestedImportance = options.optInt("importance", 5);
            int importance = requestedImportance >= 4
                    ? NotificationManager.IMPORTANCE_HIGH
                    : NotificationManager.IMPORTANCE_DEFAULT;
            String sound = options.optString("sound", "default");
            NotificationPublisher.ensureChannel(activity, id, name, description, importance, sound);
            return "{}";
        } catch (Exception error) {
            return error(error);
        }
    }

    @JavascriptInterface
    public String scheduleJson(String raw) {
        try {
            JSONObject options = new JSONObject(raw);
            JSONArray notifications = options.getJSONArray("notifications");
            JSONArray scheduled = new JSONArray();
            for (int index = 0; index < notifications.length(); index++) {
                JSONObject item = notifications.getJSONObject(index);
                int id = item.getInt("id");
                if (id <= 0) {
                    throw new IllegalArgumentException("Notification id must be positive");
                }
                JSONObject schedule = item.getJSONObject("schedule");
                Object rawAt = schedule.get("at");
                long triggerAt = rawAt instanceof Number
                        ? ((Number) rawAt).longValue()
                        : IsoTimeParser.parse(String.valueOf(rawAt));
                NotificationStore.Record record = new NotificationStore.Record(
                        id,
                        item.optString("title", "برنامه‌ریز"),
                        item.optString("body", ""),
                        item.optString("channelId", NotificationPublisher.DEFAULT_CHANNEL_ID),
                        item.optString("sound", "default"),
                        triggerAt
                );
                NotificationStore.put(activity, record);
                try {
                    AlarmScheduler.schedule(activity, record);
                } catch (RuntimeException error) {
                    NotificationStore.remove(activity, id);
                    throw error;
                }
                JSONObject confirmation = new JSONObject();
                confirmation.put("id", id);
                scheduled.put(confirmation);
            }
            JSONObject result = new JSONObject();
            result.put("notifications", scheduled);
            return result.toString();
        } catch (Exception error) {
            return error(error);
        }
    }

    @JavascriptInterface
    public String cancelJson(String raw) {
        try {
            JSONObject options = new JSONObject(raw);
            JSONArray notifications = options.optJSONArray("notifications");
            if (notifications != null) {
                for (int index = 0; index < notifications.length(); index++) {
                    int id = notifications.getJSONObject(index).getInt("id");
                    AlarmScheduler.cancel(activity, id);
                    NotificationStore.remove(activity, id);
                }
            }
            return "{}";
        } catch (Exception error) {
            return error(error);
        }
    }

    @JavascriptInterface
    public String getPendingJson() {
        try {
            return NotificationStore.pendingJson(activity).toString();
        } catch (Exception error) {
            return error(error);
        }
    }

    @JavascriptInterface
    public String openNotificationChannelSettingsJson(String raw) {
        try {
            JSONObject options = new JSONObject(raw);
            activity.openNotificationChannelSettings(
                    options.optString("channelId", NotificationPublisher.DEFAULT_CHANNEL_ID)
            );
            return "{}";
        } catch (Exception error) {
            return error(error);
        }
    }

    @JavascriptInterface
    public String widgetSyncJson(String raw) {
        try {
            WidgetStore.saveData(activity, raw);
            PlannerWidgetProvider.refreshAll(activity);
            return "{}";
        } catch (Exception error) {
            return error(error);
        }
    }

    @JavascriptInterface
    public String widgetTakePendingJson() {
        try {
            String result = WidgetStore.takePending(activity);
            PlannerWidgetProvider.refreshAll(activity);
            return result;
        } catch (Exception error) {
            return error(error);
        }
    }

    @JavascriptInterface
    public String writeFileJson(String raw) {
        try {
            JSONObject options = new JSONObject(raw);
            File target = safeCacheFile(options.getString("path"));
            File parent = target.getParentFile();
            if (parent != null && !parent.exists() && !parent.mkdirs()) {
                throw new IOException("Unable to create cache directory");
            }
            FileOutputStream output = new FileOutputStream(target, false);
            try {
                output.write(options.optString("data", "").getBytes(StandardCharsets.UTF_8));
                output.flush();
            } finally {
                output.close();
            }
            JSONObject result = new JSONObject();
            result.put("uri", CacheFileProvider.uriFor(activity, target).toString());
            return result.toString();
        } catch (Exception error) {
            return error(error);
        }
    }

    @JavascriptInterface
    public String getUriJson(String raw) {
        try {
            JSONObject options = new JSONObject(raw);
            File target = safeCacheFile(options.getString("path"));
            if (!target.isFile()) {
                throw new IOException("Backup file does not exist");
            }
            JSONObject result = new JSONObject();
            result.put("uri", CacheFileProvider.uriFor(activity, target).toString());
            return result.toString();
        } catch (Exception error) {
            return error(error);
        }
    }

    @JavascriptInterface
    public String shareJson(String raw) {
        try {
            JSONObject options = new JSONObject(raw);
            Uri uri = Uri.parse(options.getString("url"));
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("application/json");
            share.putExtra(Intent.EXTRA_STREAM, uri);
            share.putExtra(Intent.EXTRA_TEXT, options.optString("text", ""));
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            Intent chooser = Intent.createChooser(
                    share,
                    options.optString("dialogTitle", options.optString("title", "اشتراک‌گذاری"))
            );
            activity.startActivity(chooser);
            return "{}";
        } catch (Exception error) {
            return error(error);
        }
    }

    private File safeCacheFile(String requestedPath) throws IOException {
        File cacheRoot = activity.getCacheDir().getCanonicalFile();
        File target = new File(cacheRoot, requestedPath).getCanonicalFile();
        String rootPath = cacheRoot.getPath() + File.separator;
        if (!target.getPath().startsWith(rootPath)) {
            throw new SecurityException("Invalid cache path");
        }
        return target;
    }

    private String error(Exception exception) {
        JSONObject result = new JSONObject();
        try {
            result.put("error", exception.getMessage() == null
                    ? exception.getClass().getSimpleName()
                    : exception.getMessage());
        } catch (JSONException ignored) {
            return "{\"error\":\"Native bridge error\"}";
        }
        return result.toString();
    }
}
