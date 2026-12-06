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

    @Override
    @SuppressWarnings("deprecation")
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);

        webView = new WebView(this);
        webView.setBackgroundColor(Color.WHITE);
        webView.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        setContentView(buildRoot());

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
                        if (webView != null && webView.canGoBack()) {
                            webView.goBack();
                        } else {
                            finish();
                        }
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
                intent.putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "صدای یادآوری");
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
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_BACKUP) {
            onBackupPicked(resultCode == RESULT_OK && data != null ? data.getData() : null);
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
    }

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
