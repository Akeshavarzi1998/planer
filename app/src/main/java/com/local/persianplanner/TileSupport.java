package com.local.persianplanner;

import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.service.quicksettings.TileService;

/** Shared helpers for the quick-settings tiles (Android 7+). */
final class TileSupport {
    private TileSupport() {
    }

    @SuppressWarnings("deprecation")
    static void openApp(final TileService service) {
        final Intent launch = new Intent(service, MainActivity.class);
        launch.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        Runnable run = new Runnable() {
            @Override
            public void run() {
                if (Build.VERSION.SDK_INT >= 34) {
                    service.startActivityAndCollapse(PendingIntent.getActivity(service, 7401, launch,
                            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
                } else {
                    service.startActivityAndCollapse(launch);
                }
            }
        };
        if (service.isLocked()) {
            service.unlockAndRun(run);
        } else {
            run.run();
        }
    }

    /** Asks the system to redraw both tiles (date change, new data). */
    static void requestUpdate(Context context) {
        if (Build.VERSION.SDK_INT < 24) {
            return;
        }
        try {
            TileService.requestListeningState(context, new ComponentName(context, DateTileService.class));
            TileService.requestListeningState(context, new ComponentName(context, TodayTileService.class));
        } catch (RuntimeException ignored) {
            // a disabled tile throws on some versions
        }
    }
}
