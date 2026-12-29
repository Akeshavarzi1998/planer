package com.local.persianplanner;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;
import android.provider.Settings;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Locale;

/** 3.5: the phone's model, versions and everything that can keep a reminder from ringing. No identifiers. */
final class DeviceInfo {
    /** Start-up managers of phone makers; the first one that opens is used, else the app's own settings page. */
    private static final String[][] AUTOSTART = {
            {"xiaomi", "com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"},
            {"huawei", "com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"},
            {"huawei", "com.huawei.systemmanager", "com.huawei.systemmanager.appcontrol.activity.StartupAppControlActivity"},
            {"huawei", "com.huawei.systemmanager", "com.huawei.systemmanager.optimize.process.ProtectActivity"},
            {"honor", "com.hihonor.systemmanager", "com.hihonor.systemmanager.startupmgr.ui.StartupNormalAppListActivity"},
            {"oppo", "com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"},
            {"oppo", "com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity"},
            {"vivo", "com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"},
            {"samsung", "com.samsung.android.lool", "com.samsung.android.sm.battery.ui.BatteryActivity"},
    };

    private DeviceInfo() {
    }

    /** xiaomi (also Redmi, POCO), huawei, honor, oppo (also realme, OnePlus), vivo, samsung or "". */
    static String family() {
        String m = (Build.MANUFACTURER + " " + Build.BRAND).toLowerCase(Locale.ROOT);
        if (m.contains("xiaomi") || m.contains("redmi") || m.contains("poco")) {
            return "xiaomi";
        }
        if (m.contains("honor")) {
            return "honor";
        }
        if (m.contains("huawei")) {
            return "huawei";
        }
        if (m.contains("oppo") || m.contains("realme") || m.contains("oneplus")) {
            return "oppo";
        }
        return m.contains("vivo") ? "vivo" : m.contains("samsung") ? "samsung" : "";
    }

    static JSONObject json(Activity activity) {
        JSONObject out = new JSONObject();
        try {
            out.put("maker", Build.MANUFACTURER).put("model", Build.MODEL).put("family", family());
            out.put("android", Build.VERSION.RELEASE).put("sdk", Build.VERSION.SDK_INT);
            try {
                android.content.pm.PackageInfo app = activity.getPackageManager().getPackageInfo(activity.getPackageName(), 0);
                out.put("app", app.versionName);
            } catch (Exception ignored) {
                // left out
            }
            try {
                if (Build.VERSION.SDK_INT >= 26) {
                    android.content.pm.PackageInfo web = android.webkit.WebView.getCurrentWebViewPackage();
                    if (web != null) {
                        out.put("webview", web.versionName);
                    }
                }
            } catch (RuntimeException ignored) {
                // left out
            }
            NotificationManager nm = (NotificationManager) activity.getSystemService(Context.NOTIFICATION_SERVICE);
            boolean notif = Build.VERSION.SDK_INT < 24 || nm == null || nm.areNotificationsEnabled();
            out.put("notif", notif);
            boolean blocked = false;
            if (Build.VERSION.SDK_INT >= 26 && nm != null) {
                for (NotificationChannel c : nm.getNotificationChannels()) {
                    if (c.getId().startsWith("planner-reminders") && c.getImportance() == NotificationManager.IMPORTANCE_NONE) {
                        blocked = true;
                    }
                }
            }
            out.put("blocked", blocked);
            AlarmManager alarms = (AlarmManager) activity.getSystemService(Context.ALARM_SERVICE);
            out.put("exact", Build.VERSION.SDK_INT < 31 || alarms == null || alarms.canScheduleExactAlarms());
            PowerManager power = (PowerManager) activity.getSystemService(Context.POWER_SERVICE);
            out.put("battery", Build.VERSION.SDK_INT < 23 || power == null || power.isIgnoringBatteryOptimizations(activity.getPackageName()));
            out.put("saver", power != null && power.isPowerSaveMode());
            boolean dnd = Build.VERSION.SDK_INT >= 23 && nm != null
                    && nm.getCurrentInterruptionFilter() > NotificationManager.INTERRUPTION_FILTER_ALL;
            out.put("dnd", dnd);
            AudioManager audio = (AudioManager) activity.getSystemService(Context.AUDIO_SERVICE);
            if (audio != null) {
                out.put("alarmVol", percent(audio, AudioManager.STREAM_ALARM));
                out.put("notifVol", percent(audio, AudioManager.STREAM_NOTIFICATION));
            }
            SharedPreferences fired = activity.getSharedPreferences("planner_fired", Context.MODE_PRIVATE);
            out.put("firedAt", fired.getLong("at", 0)).put("firedId", fired.getInt("id", 0));
        } catch (JSONException ignored) {
            // constant keys
        }
        return out;
    }

    private static int percent(AudioManager audio, int stream) {
        int max = Math.max(1, audio.getStreamMaxVolume(stream));
        return Math.round(audio.getStreamVolume(stream) * 100f / max);
    }

    static boolean open(Activity activity, String what) {
        Uri self = Uri.parse("package:" + activity.getPackageName());
        if ("notif".equals(what) && Build.VERSION.SDK_INT >= 26) {
            Intent it = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
            it.putExtra(Settings.EXTRA_APP_PACKAGE, activity.getPackageName());
            if (go(activity, it)) {
                return true;
            }
        } else if ("exact".equals(what) && Build.VERSION.SDK_INT >= 31) {
            if (go(activity, new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, self))) {
                return true;
            }
        } else if ("battery".equals(what) && Build.VERSION.SDK_INT >= 23) {
            if (go(activity, new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))) {
                return true;
            }
        } else if ("sound".equals(what)) {
            if (go(activity, new Intent(Settings.ACTION_SOUND_SETTINGS))) {
                return true;
            }
        } else if ("autostart".equals(what)) {
            for (String[] row : AUTOSTART) {
                if (row[0].equals(family()) && go(activity, new Intent().setComponent(new ComponentName(row[1], row[2])))) {
                    return true;
                }
            }
        }
        return go(activity, new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, self));
    }

    private static boolean go(Activity activity, Intent intent) {
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            activity.startActivity(intent);
            return true;
        } catch (RuntimeException notThere) {
            return false;
        }
    }
}
