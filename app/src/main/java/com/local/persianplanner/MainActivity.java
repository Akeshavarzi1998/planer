package com.local.persianplanner;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.content.Intent;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public final class MainActivity extends Activity {
    private static final int NOTIFICATION_PERMISSION_REQUEST = 4401;

    private WebView webView;
    private LocalNotificationsBridge bridge;
    private String pendingPermissionCallback;
    private boolean awaitingExactAlarmSettings;
    /** what a launcher shortcut asked for ("new", "today", "voice"); the page takes it once */
    private volatile String pendingAction = "";

    @Override
    @SuppressWarnings("deprecation")
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);

        webView = new WebView(this);
        webView.setBackgroundColor(0xFFFAFAF7); // 3.3.3: same as the page background, no white flash on start
        webView.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        setContentView(buildRoot());
        pendingAction = actionOf(getIntent());
        quietNotification(getIntent());

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);
        settings.setAllowFileAccessFromFileURLs(false);
        settings.setAllowUniversalAccessFromFileURLs(false);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);
        settings.setMediaPlaybackRequiresUserGesture(false);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        }

        webView.setWebChromeClient(new FileChromeClient());
        webView.setWebViewClient(new LocalOnlyWebViewClient());
        bridge = new LocalNotificationsBridge(this, webView);
        webView.addJavascriptInterface(bridge, "PlannerNative");

        NotificationPublisher.ensureDefaultChannel(this);
        webView.loadUrl("file:///android_asset/index.html");
    }

    /**
     * Android 15+ (target 35/36) always draws the app edge-to-edge. Keep the page
     * out from under the status bar, navigation bar, display cutout and keyboard by
     * padding it with two bars in the old system-bar colours.
     */
    private View buildRoot() {
        if (Build.VERSION.SDK_INT < 35) {
            return webView;
        }
        final android.widget.LinearLayout root = new android.widget.LinearLayout(this);
        root.setOrientation(android.widget.LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.WHITE);
        final View top = new View(this);
        final View bottom = new View(this);
        top.setBackgroundColor(Res.color(this, "app_status_bar", 0xFFEEE8DC));
        bottom.setBackgroundColor(Res.color(this, "app_navigation_bar", Color.WHITE));
        root.addView(top, new android.widget.LinearLayout.LayoutParams(-1, 0));
        root.addView(webView, new android.widget.LinearLayout.LayoutParams(-1, 0, 1f));
        root.addView(bottom, new android.widget.LinearLayout.LayoutParams(-1, 0));
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public android.view.WindowInsets onApplyWindowInsets(View v, android.view.WindowInsets insets) {
                int types = android.view.WindowInsets.Type.systemBars()
                        | android.view.WindowInsets.Type.displayCutout();
                android.graphics.Insets bars = insets.getInsets(types);
                android.graphics.Insets ime = insets.getInsets(android.view.WindowInsets.Type.ime());
                setHeight(top, bars.top);
                setHeight(bottom, Math.max(bars.bottom, ime.bottom));
                root.setPadding(bars.left, 0, bars.right, 0);
                return android.view.WindowInsets.CONSUMED;
            }
        });
        try {
            getWindow().setNavigationBarContrastEnforced(false);
        } catch (Throwable ignored) {
            // cosmetic only
        }
        return root;
    }

    private static void setHeight(View v, int h) {
        android.view.ViewGroup.LayoutParams lp = v.getLayoutParams();
        if (lp.height != h) {
            lp.height = h;
            v.setLayoutParams(lp);
        }
    }

    public void requestNotificationAccess(final String callbackId) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                pendingPermissionCallback = callbackId;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                        && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(
                            new String[] { Manifest.permission.POST_NOTIFICATIONS },
                            NOTIFICATION_PERMISSION_REQUEST
                    );
                    return;
                }
                continueWithExactAlarmAccess();
            }
        });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_PERMISSION_REQUEST) {
            android.webkit.PermissionRequest req = pendingCameraRequest;
            pendingCameraRequest = null;
            if (req != null) {
                if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    req.grant(new String[] { android.webkit.PermissionRequest.RESOURCE_VIDEO_CAPTURE });
                } else {
                    req.deny();
                }
            }
            return;
        }
        if (requestCode != NOTIFICATION_PERMISSION_REQUEST) {
            return;
        }

        boolean granted = grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;
        if (!granted) {
            resolvePermission("denied");
            return;
        }
        continueWithExactAlarmAccess();
    }

    private void continueWithExactAlarmAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AlarmManager manager = (AlarmManager) getSystemService(ALARM_SERVICE);
            if (manager != null && !manager.canScheduleExactAlarms()) {
                try {
                    Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                    intent.setData(Uri.parse("package:" + getPackageName()));
                    awaitingExactAlarmSettings = true;
                    startActivity(intent);
                    return;
                } catch (RuntimeException ignored) {
                    // Notification permission is still usable with the inexact fallback.
                }
            }
        }
        resolvePermission("granted");
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (webView != null) {
            webView.onResume();
            webView.post(new Runnable() {
                @Override
                public void run() {
                    if (webView != null) {
                        webView.evaluateJavascript("window.dispatchEvent(new Event('plannerresume'));", null);
                    }
                }
            });
        }
        if (awaitingExactAlarmSettings) {
            awaitingExactAlarmSettings = false;
            resolvePermission("granted");
        }
    }

    @Override
    protected void onPause() {
        if (webView != null) {
            webView.onPause();
        }
        super.onPause();
    }

    public void openNotificationChannelSettings(final String channelId) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                Intent intent;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    intent = new Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS);
                    intent.putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
                    intent.putExtra(Settings.EXTRA_CHANNEL_ID, channelId);
                } else {
                    intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                    intent.setData(Uri.parse("package:" + getPackageName()));
                }
                startActivity(intent);
            }
        });
    }

    private void resolvePermission(String display) {
        if (pendingPermissionCallback == null) {
            return;
        }
        String callback = pendingPermissionCallback;
        pendingPermissionCallback = null;
        bridge.resolvePermission(callback, display, exactAlarmStatus());
    }

    String exactAlarmStatus() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return "granted";
        }
        AlarmManager manager = (AlarmManager) getSystemService(ALARM_SERVICE);
        return manager != null && manager.canScheduleExactAlarms() ? "granted" : "denied";
    }

    private final class LocalOnlyWebViewClient extends WebViewClient {
        @Override
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            return handleNavigation(request.getUrl());
        }

        @Override
        public boolean shouldOverrideUrlLoading(WebView view, String url) {
            return handleNavigation(Uri.parse(url));
        }
    }

    private boolean handleNavigation(Uri uri) {
        String destination = uri.toString();
        if (destination.startsWith("file:///android_asset/")) {
            return false;
        }

        String scheme = uri.getScheme();
        if ("https".equalsIgnoreCase(scheme)
                || "http".equalsIgnoreCase(scheme)
                || "mailto".equalsIgnoreCase(scheme)
                || "tel".equalsIgnoreCase(scheme)) {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, uri));
            } catch (RuntimeException ignored) {
                // Block the navigation when no external handler is available.
            }
        }
        return true;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (webView == null) {
            super.onBackPressed();
            return;
        }
        // let the page close an open sheet (or leave a guide chapter) first
        webView.evaluateJavascript("(window.plannerBack && window.plannerBack()) ? '1' : '0'",
                new android.webkit.ValueCallback<String>() {
                    @Override
                    public void onReceiveValue(String value) {
                        if (value != null && value.contains("1")) {
                            return;
                        }
                        // the page is a single screen, so there is no web history to walk back through
                        finish();
                    }
                });
    }

    /** «خروج» in the page's exit question. */
    public void exitApp() {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                finish();
            }
        });
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.removeJavascriptInterface("PlannerNative");
            webView.stopLoading();
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }

    private static final int PICK_SOUND = 4711;
    private String pendingSoundCallback;

    /** Opens the phone's own sound list; the answer goes to window.__PlannerSoundPicked(callbackId, uri, title). */
    public void pickSound(final String callbackId, final String current) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                pendingSoundCallback = callbackId;
                Intent intent = new Intent(RingtoneManager.ACTION_RINGTONE_PICKER);
                intent.putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE,
                        RingtoneManager.TYPE_NOTIFICATION | RingtoneManager.TYPE_ALARM | RingtoneManager.TYPE_RINGTONE);
                intent.putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false);
                intent.putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true);
                intent.putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, T.t(MainActivity.this, "صدای یادآوری"));
                if (current != null && current.length() > 0) {
                    try {
                        intent.putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(current));
                    } catch (Exception ignored) {
                        // no current sound
                    }
                }
                try {
                    startActivityForResult(intent, PICK_SOUND);
                } catch (Exception e) {
                    finishSoundPick("", "");
                }
            }
        });
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        quietNotification(intent);
        String a = actionOf(intent);
        if (a.length() > 0 && webView != null) {
            pendingAction = a;
            webView.post(new Runnable() {
                @Override
                public void run() {
                    webView.evaluateJavascript("window.__plannerTakeAction && window.__plannerTakeAction();", null);
                }
            });
        }
    }

    /** 3.5: opening the app from a ringing reminder stops the ring and clears that reminder. */
    private void quietNotification(Intent intent) {
        int id = intent == null ? 0 : intent.getIntExtra("notifId", 0);
        if (id == 0) {
            return;
        }
        RingService.silence();
        android.app.NotificationManager manager = (android.app.NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.cancel(id);
        }
    }

    private static String actionOf(Intent intent) {
        if (intent == null) {
            return "";
        }
        String a = intent.getStringExtra("plannerAction");
        return a == null ? "" : a;
    }

    public String takeAction() {
        String a = pendingAction;
        pendingAction = "";
        return a == null ? "" : a;
    }

    /** Long-press shortcuts on the launcher icon (Android 7.1+). Empty labels = remove them. */
    public void setShortcuts(org.json.JSONArray items) {
        if (Build.VERSION.SDK_INT < 25) {
            return;
        }
        try {
            android.content.pm.ShortcutManager sm = getSystemService(android.content.pm.ShortcutManager.class);
            if (sm == null) {
                return;
            }
            java.util.ArrayList<android.content.pm.ShortcutInfo> list = new java.util.ArrayList<>();
            for (int i = 0; items != null && i < items.length() && i < 4; i++) {
                org.json.JSONObject o = items.getJSONObject(i);
                String id = o.optString("id");
                Intent it = new Intent(this, MainActivity.class);
                it.setAction(Intent.ACTION_VIEW);
                it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                it.putExtra("plannerAction", id);
                int icon = Res.drawable(this, "sc_" + id);
                android.content.pm.ShortcutInfo.Builder b = new android.content.pm.ShortcutInfo.Builder(this, id)
                        .setShortLabel(o.optString("label", id))
                        .setLongLabel(o.optString("label", id))
                        .setIntent(it);
                if (icon != 0) {
                    b.setIcon(android.graphics.drawable.Icon.createWithResource(this, icon));
                }
                list.add(b.build());
            }
            sm.setDynamicShortcuts(list);
        } catch (Exception ignored) {
            // shortcuts are a convenience only
        }
    }

    /** "bazaar", "myket" or "play": written into assets/store.txt by the build script. */
    public String storeName() {
        try {
            java.io.InputStream in = getAssets().open("store.txt");
            byte[] buf = new byte[32];
            int n = in.read(buf);
            in.close();
            String s = n > 0 ? new String(buf, 0, n, "UTF-8").trim() : "";
            return s.length() > 0 ? s : "bazaar";
        } catch (Exception e) {
            return "bazaar";
        }
    }

    /** Opens the rating page of the store this APK was built for. */
    public boolean openRating() {
        String pkg = getPackageName();
        String store = storeName();
        Intent intent;
        String web;
        if ("myket".equals(store)) {
            intent = new Intent(Intent.ACTION_VIEW, Uri.parse("myket://comment?id=" + pkg));
            intent.setPackage("ir.mservices.market");
            web = "https://myket.ir/app/" + pkg;
        } else if ("play".equals(store)) {
            intent = new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=" + pkg));
            intent.setPackage("com.android.vending");
            web = "https://play.google.com/store/apps/details?id=" + pkg;
        } else {
            intent = new Intent(Intent.ACTION_EDIT, Uri.parse("bazaar://details?id=" + pkg));
            intent.setPackage("com.farsitel.bazaar");
            web = "https://cafebazaar.ir/app/" + pkg;
        }
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            return true;
        } catch (Exception e) {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(web)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                return true;
            } catch (Exception e2) {
                return false;
            }
        }
    }

    private String speechCallback;

    /**
     * Voice input through the phone's own speech service (usually Google). That service
     * records, so this app never asks for the microphone itself.
     */
    public String startSpeech(final String callbackId, final String lang, final String prompt) {
        Intent intent = new Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, lang);
        intent.putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, lang);
        intent.putExtra(android.speech.RecognizerIntent.EXTRA_PROMPT, prompt);
        intent.putExtra(android.speech.RecognizerIntent.EXTRA_MAX_RESULTS, 1);
        speechCallback = callbackId;
        try {
            startActivityForResult(intent, SPEECH);
            return "";
        } catch (Exception e) {
            speechCallback = null;
            return "unavailable";
        }
    }

    private void finishSpeech(boolean ok, String text, String err) {
        if (speechCallback == null || webView == null) {
            return;
        }
        final String script = "window.__PlannerSpeech && window.__PlannerSpeech(" + org.json.JSONObject.quote(speechCallback) + ","
                + (ok ? "true" : "false") + "," + org.json.JSONObject.quote(text) + "," + org.json.JSONObject.quote(err) + ");";
        speechCallback = null;
        webView.post(new Runnable() {
            @Override
            public void run() {
                webView.evaluateJavascript(script, null);
            }
        });
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == SPEECH) {
            java.util.ArrayList<String> res = data == null ? null
                    : data.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS);
            if (resultCode == RESULT_OK && res != null && !res.isEmpty()) {
                finishSpeech(true, res.get(0), "");
            } else {
                finishSpeech(false, "", resultCode == RESULT_CANCELED ? "cancel" : "nomatch");
            }
            return;
        }
        if (requestCode == PICK_ATT) {
            onAttPicked(resultCode == RESULT_OK && data != null ? data.getData() : null);
            return;
        }
        if (requestCode == PICK_BACKUP) {
            onBackupPicked(resultCode == RESULT_OK && data != null ? data.getData() : null);
            return;
        }
        if (requestCode == PICK_BACKUP_DIR) {
            onBackupDirPicked(resultCode == RESULT_OK && data != null ? data.getData() : null,
                    data == null ? 0 : data.getFlags());
            return;
        }
        if (requestCode == FILE_CHOOSER) {
            android.webkit.ValueCallback<Uri[]> cb = fileCallback;
            fileCallback = null;
            if (cb != null) {
                Uri u = resultCode == RESULT_OK && data != null ? data.getData() : null;
                cb.onReceiveValue(u == null ? null : new Uri[] { u });
            }
            return;
        }
        if (requestCode != PICK_SOUND) {
            return;
        }
        Uri uri = null;
        if (resultCode == RESULT_OK && data != null) {
            uri = data.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI);
        }
        String title = "";
        if (uri != null) {
            try {
                Ringtone r = RingtoneManager.getRingtone(this, uri);
                if (r != null) {
                    title = r.getTitle(this);
                }
            } catch (Exception ignored) {
                // no title
            }
        }
        finishSoundPick(uri == null ? "" : uri.toString(), title == null ? "" : title);
    }

    private void finishSoundPick(String uri, String title) {
        if (pendingSoundCallback == null || webView == null) {
            return;
        }
        final String script = "window.__PlannerSoundPicked && window.__PlannerSoundPicked("
                + org.json.JSONObject.quote(pendingSoundCallback) + "," + org.json.JSONObject.quote(uri) + ","
                + org.json.JSONObject.quote(title) + ");";
        pendingSoundCallback = null;
        webView.post(new Runnable() {
            @Override
            public void run() {
                webView.evaluateJavascript(script, null);
            }
        });
    }

    private static final int PICK_BACKUP = 4712;
    private static final int FILE_CHOOSER = 4713;
    private static final int SPEECH = 4714;
    private static final int PICK_ATT = 4715;
    private static final int PICK_BACKUP_DIR = 4716;
    private String pendingDirCallback;

    /** Opens the system folder chooser; the answer goes to window.__PlannerDirPicked(cb, ok, uri, label). */
    public void pickBackupDir(final String callbackId) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                pendingDirCallback = callbackId;
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                        | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
                try {
                    startActivityForResult(intent, PICK_BACKUP_DIR);
                } catch (Exception e) {
                    finishDirPick(false, "no-picker", "");
                }
            }
        });
    }

    private void onBackupDirPicked(Uri uri, int flags) {
        if (uri == null) {
            finishDirPick(false, "cancel", "");
            return;
        }
        try {
            getContentResolver().takePersistableUriPermission(uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        } catch (Exception e) {
            finishDirPick(false, "permission", "");
            return;
        }
        finishDirPick(true, uri.toString(), BackupFiles.label(uri));
    }

    private void finishDirPick(boolean ok, String uri, String label) {
        if (pendingDirCallback == null || webView == null) {
            return;
        }
        final String script = "window.__PlannerDirPicked && window.__PlannerDirPicked("
                + org.json.JSONObject.quote(pendingDirCallback) + "," + ok + ","
                + org.json.JSONObject.quote(uri) + "," + org.json.JSONObject.quote(label) + ");";
        pendingDirCallback = null;
        webView.post(new Runnable() {
            @Override
            public void run() {
                webView.evaluateJavascript(script, null);
            }
        });
    }
    private static final long MAX_ATT_BYTES = 25L * 1024 * 1024;
    private String attCallback;

    /** Attach a photo or file to a task: the user picks it, a private copy is kept in files/att. */
    public void pickAttachment(final String callbackId) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                attCallback = callbackId;
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("*/*");
                try {
                    startActivityForResult(intent, PICK_ATT);
                } catch (Exception e) {
                    Intent alt = new Intent(Intent.ACTION_GET_CONTENT);
                    alt.addCategory(Intent.CATEGORY_OPENABLE);
                    alt.setType("*/*");
                    try {
                        startActivityForResult(alt, PICK_ATT);
                    } catch (Exception e2) {
                        finishAtt(false, "no-picker");
                    }
                }
            }
        });
    }

    private void onAttPicked(final Uri uri) {
        if (uri == null) {
            finishAtt(false, "cancel");
            return;
        }
        new Thread(new Runnable() {
            @Override
            public void run() {
                String name = "file";
                long size = -1;
                try {
                    android.database.Cursor c = getContentResolver().query(uri, null, null, null, null);
                    if (c != null) {
                        try {
                            if (c.moveToFirst()) {
                                int ni = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);
                                int si = c.getColumnIndex(android.provider.OpenableColumns.SIZE);
                                if (ni >= 0 && c.getString(ni) != null) {
                                    name = c.getString(ni);
                                }
                                if (si >= 0 && !c.isNull(si)) {
                                    size = c.getLong(si);
                                }
                            }
                        } finally {
                            c.close();
                        }
                    }
                    if (size > MAX_ATT_BYTES) {
                        finishAtt(false, "too-big");
                        return;
                    }
                    String safe = name.replaceAll("[\\\\/:*?\"<>|\\u0000-\\u001f]", "_");
                    if (safe.length() > 80) {
                        safe = safe.substring(safe.length() - 80);
                    }
                    String id = Long.toString(System.currentTimeMillis(), 36)
                            + Integer.toString((int) (Math.random() * 1296), 36);
                    java.io.File out = new java.io.File(AttProvider.dir(MainActivity.this), id + "-" + safe);
                    java.io.InputStream in = getContentResolver().openInputStream(uri);
                    java.io.OutputStream os = new java.io.FileOutputStream(out);
                    long total = 0;
                    try {
                        byte[] buf = new byte[65536];
                        int n;
                        while ((n = in.read(buf)) > 0) {
                            total += n;
                            if (total > MAX_ATT_BYTES) {
                                throw new java.io.IOException("too-big");
                            }
                            os.write(buf, 0, n);
                        }
                    } finally {
                        in.close();
                        os.close();
                    }
                    String mime = getContentResolver().getType(uri);
                    org.json.JSONObject r = new org.json.JSONObject();
                    r.put("id", id);
                    r.put("file", out.getName());
                    r.put("name", name);
                    r.put("mime", mime == null ? "" : mime);
                    r.put("size", total);
                    r.put("url", Uri.fromFile(out).toString());
                    finishAtt(true, r.toString());
                } catch (Exception e) {
                    finishAtt(false, "too-big".equals(e.getMessage()) ? "too-big" : "error");
                }
            }
        }).start();
    }

    private void finishAtt(boolean ok, String payload) {
        if (attCallback == null || webView == null) {
            return;
        }
        final String script = "window.__PlannerAttPicked && window.__PlannerAttPicked(" + org.json.JSONObject.quote(attCallback) + ","
                + (ok ? "true" : "false") + "," + org.json.JSONObject.quote(payload) + ");";
        attCallback = null;
        webView.post(new Runnable() {
            @Override
            public void run() {
                webView.evaluateJavascript(script, null);
            }
        });
    }

    /** Opens an attachment in the app the user picks (photo viewer, PDF reader, ...). */
    public boolean openAttachment(String file, String mime) {
        java.io.File f = new java.io.File(AttProvider.dir(this), file);
        if (file.contains("/") || !f.isFile()) {
            return false;
        }
        Intent v = new Intent(Intent.ACTION_VIEW);
        v.setDataAndType(AttProvider.uriFor(file), mime == null || mime.length() == 0 ? "*/*" : mime);
        v.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            startActivity(Intent.createChooser(v, null).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** Deletes attachment copies that no task uses any more. */
    public int cleanAttachments(java.util.Set<String> keep) {
        java.io.File[] all = AttProvider.dir(this).listFiles();
        int n = 0;
        if (all == null) {
            return 0;
        }
        for (java.io.File f : all) {
            if (!keep.contains(f.getName()) && System.currentTimeMillis() - f.lastModified() > 3600_000L && f.delete()) {
                n++;
            }
        }
        return n;
    }
    private static final int MAX_BACKUP_BYTES = 40 * 1024 * 1024;
    private String pendingBackupCallback;
    private android.webkit.ValueCallback<Uri[]> fileCallback;

    /** Any <input type=file> in the page: the phone's own file picker, every file type allowed. */
    private final class FileChromeClient extends WebChromeClient {
        @Override
        public boolean onShowFileChooser(WebView view, android.webkit.ValueCallback<Uri[]> callback,
                FileChooserParams params) {
            if (fileCallback != null) {
                fileCallback.onReceiveValue(null);
            }
            fileCallback = callback;
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            try {
                startActivityForResult(intent, FILE_CHOOSER);
                return true;
            } catch (Exception e) {
                fileCallback = null;
                return false;
            }
        }

        /** The QR receiver asks for the camera; Android asks the user only now, never at install. */
        @Override
        public void onPermissionRequest(final android.webkit.PermissionRequest request) {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    boolean video = false;
                    for (String r : request.getResources()) {
                        if (android.webkit.PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(r)) {
                            video = true;
                        }
                    }
                    if (!video) {
                        request.deny();
                        return;
                    }
                    if (Build.VERSION.SDK_INT >= 23
                            && checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                        if (pendingCameraRequest != null) {
                            pendingCameraRequest.deny();
                        }
                        pendingCameraRequest = request;
                        requestPermissions(new String[] { Manifest.permission.CAMERA }, CAMERA_PERMISSION_REQUEST);
                        return;
                    }
                    request.grant(new String[] { android.webkit.PermissionRequest.RESOURCE_VIDEO_CAPTURE });
                }
            });
        }
    }

    private static final int CAMERA_PERMISSION_REQUEST = 4402;
    private android.webkit.PermissionRequest pendingCameraRequest;

    /**
     * Opens the phone's file picker for a backup (.json, any folder, Download/Barnameriz included).
     * The text goes to window.__PlannerBackupPicked(callbackId, ok, text, name).
     */
    public void pickBackup(final String callbackId) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                pendingBackupCallback = callbackId;
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                // backups often show up as "octet-stream" or "text": allow all, the page checks the content
                intent.setType("*/*");
                intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[] {
                        "application/json", "application/octet-stream", "text/plain", "text/json", "*/*" });
                try {
                    startActivityForResult(intent, PICK_BACKUP);
                } catch (Exception e) {
                    try {
                        Intent alt = new Intent(Intent.ACTION_GET_CONTENT);
                        alt.addCategory(Intent.CATEGORY_OPENABLE);
                        alt.setType("*/*");
                        startActivityForResult(alt, PICK_BACKUP);
                    } catch (Exception e2) {
                        finishBackupPick(false, "no-picker", "");
                    }
                }
            }
        });
    }

    private void onBackupPicked(final Uri uri) {
        if (uri == null) {
            finishBackupPick(false, "cancel", "");
            return;
        }
        new Thread(new Runnable() {
            @Override
            public void run() {
                String name = "";
                try {
                    android.database.Cursor c = getContentResolver().query(uri,
                            new String[] { android.provider.OpenableColumns.DISPLAY_NAME }, null, null, null);
                    if (c != null) {
                        try {
                            if (c.moveToFirst()) {
                                name = c.getString(0);
                            }
                        } finally {
                            c.close();
                        }
                    }
                } catch (Exception ignored) {
                    // name is optional
                }
                try {
                    java.io.InputStream in = getContentResolver().openInputStream(uri);
                    if (in == null) {
                        throw new java.io.IOException("open");
                    }
                    java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
                    try {
                        byte[] buf = new byte[65536];
                        int n;
                        while ((n = in.read(buf)) > 0) {
                            out.write(buf, 0, n);
                            if (out.size() > MAX_BACKUP_BYTES) {
                                throw new java.io.IOException("too-big");
                            }
                        }
                    } finally {
                        in.close();
                    }
                    String text = new String(out.toByteArray(), java.nio.charset.StandardCharsets.UTF_8);
                    if (text.length() > 0 && text.charAt(0) == '\uFEFF') {
                        text = text.substring(1);
                    }
                    finishBackupPick(true, text, name == null ? "" : name);
                } catch (Exception e) {
                    finishBackupPick(false, String.valueOf(e.getMessage()), name == null ? "" : name);
                }
            }
        }).start();
    }

    private void finishBackupPick(boolean ok, String text, String name) {
        if (pendingBackupCallback == null || webView == null) {
            return;
        }
        final String script = "window.__PlannerBackupPicked && window.__PlannerBackupPicked("
                + org.json.JSONObject.quote(pendingBackupCallback) + "," + ok + ","
                + org.json.JSONObject.quote(text) + "," + org.json.JSONObject.quote(name) + ");";
        pendingBackupCallback = null;
        webView.post(new Runnable() {
            @Override
            public void run() {
                webView.evaluateJavascript(script, null);
            }
        });
    }
}
