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
    public void exitApp() {
        activity.exitApp();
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
                NotificationActionReceiver.rememberRef(activity, id, item.optString("ref", ""));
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
            OngoingNotifier.clearDismissed(activity);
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

    /** Reads (empty patch) or changes the settings of the notification, tiles and widgets. */
    @JavascriptInterface
    public String sysConfigJson(String raw) {
        try {
            JSONObject patch = raw == null || raw.trim().length() == 0 ? new JSONObject() : new JSONObject(raw);
            JSONObject cfg = patch.length() == 0 ? SysConfig.get(activity) : SysConfig.merge(activity, patch);
            if (patch.length() > 0) {
                if (patch.has("ongoing") && patch.optBoolean("ongoing")) {
                    OngoingNotifier.clearDismissed(activity);
                }
                PlannerWidgetProvider.refreshAll(activity);
            }
            JSONObject result = new JSONObject(cfg.toString());
            result.put("sdk", Build.VERSION.SDK_INT);
            result.put("tiles", Build.VERSION.SDK_INT >= 24);
            result.put("canAddTile", Build.VERSION.SDK_INT >= 33);
            return result.toString();
        } catch (Exception error) {
            return error(error);
        }
    }

    /** Android 13+: asks the system to put one of our tiles into the quick settings panel. */
    @JavascriptInterface
    public String requestAddTileJson(String which) {
        if (Build.VERSION.SDK_INT < 33) {
            return "{\"ok\":false}";
        }
        try {
            final boolean date = "date".equals(which);
            android.app.StatusBarManager bar = activity.getSystemService(android.app.StatusBarManager.class);
            android.content.ComponentName component = new android.content.ComponentName(activity,
                    date ? DateTileService.class : TodayTileService.class);
            android.graphics.drawable.Icon icon = android.graphics.drawable.Icon.createWithResource(activity,
                    Res.drawable(activity, date ? "ic_tile_date" : "ic_tile_tasks"));
            bar.requestAddTileService(component, date ? "تاریخ امروز" : "کارهای امروز", icon,
                    activity.getMainExecutor(), new java.util.function.Consumer<Integer>() {
                        @Override
                        public void accept(Integer result) {
                            // nothing to do: the tile shows up in the panel when the user agrees
                        }
                    });
            return "{\"ok\":true}";
        } catch (Exception error) {
            return error(error);
        }
    }

    /** Voice input; raw: {"callback","lang","prompt"}. Answer arrives in window.__PlannerSpeech. */
    @JavascriptInterface
    public String speechJson(String raw) {
        try {
            final JSONObject o = new JSONObject(raw);
            final String[] err = { "" };
            final java.util.concurrent.CountDownLatch done = new java.util.concurrent.CountDownLatch(1);
            activity.runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    err[0] = activity.startSpeech(o.optString("callback"), o.optString("lang", "fa-IR"), o.optString("prompt"));
                    done.countDown();
                }
            });
            done.await(2, java.util.concurrent.TimeUnit.SECONDS);
            JSONObject r = new JSONObject();
            if (err[0] != null && err[0].length() > 0) {
                r.put("error", err[0]);
            }
            return r.toString();
        } catch (Exception error) {
            return error(error);
        }
    }

    /** The launcher-shortcut action waiting for the page ("" when none). */
    @JavascriptInterface
    public String takeActionJson() {
        try {
            return new JSONObject().put("action", activity.takeAction()).toString();
        } catch (Exception error) {
            return error(error);
        }
    }

    /** raw: [{"id":"new","label":"..."}, ...]; [] removes them. */
    @JavascriptInterface
    public String shortcutsJson(String raw) {
        try {
            final org.json.JSONArray a = new org.json.JSONArray(raw);
            activity.runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    activity.setShortcuts(a);
                }
            });
            return "{}";
        } catch (Exception error) {
            return error(error);
        }
    }

    /**
     * 3.3.4: the planner's data also lives in a file of the app's own storage (no size limit, unlike the
     * WebView storage). Written atomically: a temporary file is renamed over the old one.
     */
    @JavascriptInterface
    public String dataWrite(String json) {
        if (json == null || json.length() < 2) {
            return "bad";
        }
        java.io.File dir = activity.getFilesDir();
        java.io.File tmp = new java.io.File(dir, "planner-data.json.tmp");
        java.io.File out = new java.io.File(dir, "planner-data.json");
        java.io.FileOutputStream stream = null;
        try {
            stream = new java.io.FileOutputStream(tmp);
            stream.write(json.getBytes("UTF-8"));
            stream.getFD().sync();
            stream.close();
            stream = null;
            if (!tmp.renameTo(out)) {
                out.delete();
                if (!tmp.renameTo(out)) {
                    return "rename";
                }
            }
            return "ok";
        } catch (Exception error) {
            return "error";
        } finally {
            if (stream != null) {
                try {
                    stream.close();
                } catch (Exception ignored) {
                    // nothing more to do
                }
            }
        }
    }

    @JavascriptInterface
    public String dataRead() {
        java.io.File in = new java.io.File(activity.getFilesDir(), "planner-data.json");
        if (!in.exists()) {
            return "";
        }
        java.io.FileInputStream stream = null;
        try {
            stream = new java.io.FileInputStream(in);
            java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream((int) Math.max(1024, in.length()));
            byte[] buf = new byte[65536];
            int n;
            while ((n = stream.read(buf)) > 0) {
                bytes.write(buf, 0, n);
            }
            return bytes.toString("UTF-8");
        } catch (Exception error) {
            return "";
        } finally {
            if (stream != null) {
                try {
                    stream.close();
                } catch (Exception ignored) {
                    // nothing more to do
                }
            }
        }
    }

    /** Which store this APK was built for. */
    @JavascriptInterface
    public String storeJson() {
        try {
            JSONObject out = new JSONObject().put("store", activity.storeName());
            try {
                android.content.pm.PackageInfo info = activity.getPackageManager().getPackageInfo(activity.getPackageName(), 0);
                out.put("version", info.versionName); // 3.3.3: the About card shows the real build version
            } catch (Exception ignored) {
                // version stays out; the page falls back to its own
            }
            return out.toString();
        } catch (Exception error) {
            return error(error);
        }
    }

    @JavascriptInterface
    public String rateJson() {
        try {
            final boolean[] ok = { false };
            final java.util.concurrent.CountDownLatch done = new java.util.concurrent.CountDownLatch(1);
            activity.runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    ok[0] = activity.openRating();
                    done.countDown();
                }
            });
            done.await(2, java.util.concurrent.TimeUnit.SECONDS);
            return new JSONObject().put("ok", ok[0]).toString();
        } catch (Exception error) {
            return error(error);
        }
    }

    /** Task attachments: pick (answer in window.__PlannerAttPicked), open, clean up unused copies. */
    @JavascriptInterface
    public String pickAttachJson(String raw) {
        try {
            activity.pickAttachment(new JSONObject(raw).optString("callback"));
            return "{}";
        } catch (Exception error) {
            return error(error);
        }
    }

    @JavascriptInterface
    public String openAttachJson(String raw) {
        try {
            final JSONObject o = new JSONObject(raw);
            final boolean[] ok = { false };
            final java.util.concurrent.CountDownLatch done = new java.util.concurrent.CountDownLatch(1);
            activity.runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    ok[0] = activity.openAttachment(o.optString("file"), o.optString("mime"));
                    done.countDown();
                }
            });
            done.await(2, java.util.concurrent.TimeUnit.SECONDS);
            return new JSONObject().put("ok", ok[0]).toString();
        } catch (Exception error) {
            return error(error);
        }
    }

    @JavascriptInterface
    public String attCleanupJson(String raw) {
        try {
            org.json.JSONArray a = new JSONObject(raw).optJSONArray("keep");
            java.util.HashSet<String> keep = new java.util.HashSet<>();
            for (int i = 0; a != null && i < a.length(); i++) {
                keep.add(a.optString(i));
            }
            return new JSONObject().put("deleted", activity.cleanAttachments(keep)).toString();
        } catch (Exception error) {
            return error(error);
        }
    }

    /** Opens the phone's file picker for a backup file; see MainActivity.pickBackup. raw: {"callback":"id"} */
    @JavascriptInterface
    public String pickBackupJson(String raw) {
        try {
            JSONObject o = new JSONObject(raw);
            activity.pickBackup(o.optString("callback"));
            return "{}";
        } catch (Exception error) {
            return error(error);
        }
    }

    /**
     * Saves a backup file. raw: {name, data, dir?, keep?, prefix?}
     * dir = a folder the user picked (tree uri); otherwise Download/Barnameriz on Android 10+,
     * the app's own folder before that. With keep > 0, only the newest `keep` files whose
     * name starts with `prefix` are kept in that folder (a file with the same name is replaced).
     */
    @JavascriptInterface
    public String autoBackupJson(String raw) {
        try {
            JSONObject options = new JSONObject(raw);
            String name = options.getString("name").replaceAll("[^A-Za-z0-9._-]", "_");
            byte[] bytes = options.optString("data", "").getBytes(StandardCharsets.UTF_8);
            String dir = options.optString("dir", "");
            int keep = options.optInt("keep", 0);
            String prefix = options.optString("prefix", "").replaceAll("[^A-Za-z0-9._-]", "_");
            JSONObject result = new JSONObject();
            if (dir.length() > 0) {
                try {
                    String where = BackupFiles.writeTree(activity, Uri.parse(dir), name, bytes);
                    result.put("path", where);
                    if (keep > 0 && prefix.length() > 0) {
                        result.put("pruned", BackupFiles.pruneTree(activity, Uri.parse(dir), prefix, keep));
                    }
                    return result.toString();
                } catch (Exception treeError) {
                    result.put("dirFailed", true);
                }
            }
            result.put("path", BackupFiles.writeDefault(activity, name, bytes));
            if (keep > 0 && prefix.length() > 0) {
                result.put("pruned", BackupFiles.pruneDefault(activity, prefix, keep));
            }
            return result.toString();
        } catch (Exception error) {
            return error(error);
        }
    }

    /** Removes old automatic backups. raw: {dir?, keep, prefix} -> {pruned} */
    @JavascriptInterface
    public String pruneBackupsJson(String raw) {
        try {
            JSONObject options = new JSONObject(raw);
            String dir = options.optString("dir", "");
            int keep = Math.max(1, options.optInt("keep", 5));
            String prefix = options.optString("prefix", "").replaceAll("[^A-Za-z0-9._-]", "_");
            if (prefix.length() == 0) {
                throw new IOException("prefix");
            }
            int n = 0;
            if (dir.length() > 0) {
                try {
                    n += BackupFiles.pruneTree(activity, Uri.parse(dir), prefix, keep);
                } catch (Exception ignored) {
                    // folder no longer reachable
                }
            }
            n += BackupFiles.pruneDefault(activity, prefix, keep);
            return new JSONObject().put("pruned", n).toString();
        } catch (Exception error) {
            return error(error);
        }
    }

    /** Lets the user choose the backup folder. raw: {"callback":"id"}; answer via window.__PlannerDirPicked. */
    @JavascriptInterface
    public String pickBackupDirJson(String raw) {
        try {
            activity.pickBackupDir(new JSONObject(raw).optString("callback"));
            return "{}";
        } catch (Exception error) {
            return error(error);
        }
    }

    /** Gives back the permission for a folder that is no longer used. raw: {"dir":"uri"} */
    @JavascriptInterface
    public String releaseBackupDirJson(String raw) {
        try {
            String dir = new JSONObject(raw).optString("dir", "");
            if (dir.length() > 0) {
                activity.getContentResolver().releasePersistableUriPermission(Uri.parse(dir),
                        Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            }
            return "{}";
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

    // Turns the counselor report (HTML) into a PDF through the system print dialog ("Save as PDF").
    // The page is laid out in a separate, invisible WebView so the app screen is not touched.
    private WebView printWebView;

    @JavascriptInterface
    public void printHtml(final String html, final String name) {
        if (html == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.KITKAT) return;
        final String jobName = (name == null || name.trim().isEmpty()) ? "planner-report" : name.trim();
        activity.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                final WebView pv = new WebView(activity);
                pv.getSettings().setJavaScriptEnabled(false);
                pv.getSettings().setAllowFileAccess(true);
                pv.setWebViewClient(new android.webkit.WebViewClient() {
                    @Override
                    public void onPageFinished(WebView view, String url) {
                        try {
                            android.print.PrintManager pm = (android.print.PrintManager) activity.getSystemService(android.content.Context.PRINT_SERVICE);
                            if (pm == null) return;
                            android.print.PrintDocumentAdapter adapter = Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP
                                    ? view.createPrintDocumentAdapter(jobName)
                                    : view.createPrintDocumentAdapter();
                            pm.print(jobName, adapter, new android.print.PrintAttributes.Builder()
                                    .setMediaSize(android.print.PrintAttributes.MediaSize.ISO_A4)
                                    .build());
                        } catch (RuntimeException ignored) {
                        }
                    }
                });
                printWebView = pv;   // keep a reference until printing is done
                pv.loadDataWithBaseURL("file:///android_asset/", html, "text/html", "UTF-8", null);
            }
        });
    }

    /** Opens the phone's sound picker. raw: {"callback":"id","current":"content://..."} */
    @JavascriptInterface
    public String pickSoundJson(String raw) {
        try {
            JSONObject o = new JSONObject(raw);
            activity.pickSound(o.optString("callback"), o.optString("current"));
            return "{}";
        } catch (Exception error) {
            return error(error);
        }
    }

    /** Plays a sample. raw: {"sound":"default|planner_soft|uri:...","vol":70}; vol < 0 uses the notification stream. */
    @JavascriptInterface
    public String previewSoundJson(String raw) {
        try {
            JSONObject o = new JSONObject(raw);
            String sound = o.optString("sound", "default");
            int vol = o.optInt("vol", -1);
            if ("stop".equals(sound)) {
                SoundPlayer.stop();
                return "{}";
            }
            android.net.Uri uri = NotificationPublisher.soundUri(activity, sound);
            if (uri == null) {
                return "{}";
            }
            if (vol >= 0) {
                SoundPlayer.play(activity, uri, vol);
            } else {
                android.media.Ringtone r = android.media.RingtoneManager.getRingtone(activity, uri);
                if (r != null) {
                    r.play();
                }
            }
            return "{}";
        } catch (Exception error) {
            return error(error);
        }
    }
}
