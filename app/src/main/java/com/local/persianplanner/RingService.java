package com.local.persianplanner;

import android.app.Notification;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;

import org.json.JSONObject;

/**
 * 3.5: keeps a reminder ringing for the length the user chose. A notification channel plays a sound only once, and
 * a plain receiver may be frozen or stopped by the phone after a few seconds, so the ring runs in a foreground
 * service whose notification is the reminder itself; when the ring ends the reminder stays in the shade.
 */
public final class RingService extends Service {
    /** Longest ring the settings offer ("until I close it" is this long too). */
    static final int MAX_SECONDS = 300;
    private static RingService current;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable end = new Runnable() {
        @Override
        public void run() {
            finish();
        }
    };
    private PowerManager.WakeLock wake;

    /** Starts ringing; false when the phone does not allow it now (the caller then rings once by itself). */
    static boolean start(Context context, NotificationStore.Record record) {
        try {
            Intent intent = new Intent(context, RingService.class);
            intent.putExtra("record", record.toJson().toString());
            if (Build.VERSION.SDK_INT >= 26) {
                context.startForegroundService(intent);
            } else {
                context.startService(intent);
            }
            return true;
        } catch (Exception notAllowed) {
            return false;
        }
    }

    /** Stops whatever is ringing; the reminder itself stays in the shade. */
    static void silence() {
        SoundPlayer.stop();
        RingService service = current;
        if (service != null) {
            service.finish();
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        NotificationStore.Record record = null;
        try {
            record = NotificationStore.Record.fromJson(new JSONObject(intent.getStringExtra("record")));
        } catch (Exception malformed) {
            stopSelf();
            return START_NOT_STICKY;
        }
        detach();   // a second reminder while the first still rings: the first one stays in the shade, quiet
        handler.removeCallbacks(end);
        current = this;
        Notification notification = NotificationPublisher.build(this, record, NotificationPublisher.RING_CHANNEL, true);
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(record.id, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
            } else {
                startForeground(record.id, notification);
            }
        } catch (RuntimeException notAllowed) {
            NotificationPublisher.ringOnce(this, record);
            NotificationPublisher.notify(this, record.id, notification);
            current = null;
            stopSelf();
            return START_NOT_STICKY;
        }
        int seconds = Math.max(3, Math.min(MAX_SECONDS, record.opt().optInt("secs", 0)));
        try {
            PowerManager power = (PowerManager) getSystemService(Context.POWER_SERVICE);
            if (power != null && wake == null) {
                wake = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "planner:ring");
                wake.setReferenceCounted(false);
            }
            if (wake != null) {
                wake.acquire((seconds + 5) * 1000L);
            }
        } catch (RuntimeException ignored) {
            // the ring still works while the phone is awake
        }
        Uri uri = NotificationPublisher.soundUri(this, record.sound);
        int volume = NotificationPublisher.volume(record.sound);
        SoundPlayer.play(this, uri, volume < 0 ? 100 : volume, true, seconds * 1000L);
        Vib.play(this, record.opt().optInt("vib", Vib.NORMAL), seconds * 1000L);
        handler.postDelayed(end, seconds * 1000L);
        return START_NOT_STICKY;
    }

    @SuppressWarnings("deprecation")
    private void detach() {
        try {
            if (Build.VERSION.SDK_INT >= 24) {
                stopForeground(STOP_FOREGROUND_DETACH);
            } else {
                stopForeground(false);
            }
        } catch (RuntimeException ignored) {
            // nothing was in the foreground
        }
    }

    private void finish() {
        handler.removeCallbacks(end);
        SoundPlayer.stop();
        Vib.stop(this);
        if (wake != null && wake.isHeld()) {
            wake.release();
        }
        detach();
        current = null;
        stopSelf();
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(end);
        if (current == this) {
            SoundPlayer.stop();
            Vib.stop(this);
            current = null;
        }
        if (wake != null && wake.isHeld()) {
            wake.release();
        }
        super.onDestroy();
    }
}
