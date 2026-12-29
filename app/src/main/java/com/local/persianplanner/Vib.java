package com.local.persianplanner;

import android.content.Context;
import android.media.AudioAttributes;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;

/** 3.5: the vibration chosen for a reminder: 0 off, 1 one short, 2 normal, 3 all the time it rings. */
final class Vib {
    static final int OFF = 0;
    static final int SHORT = 1;
    static final int NORMAL = 2;
    static final int LONG = 3;

    private Vib() {
    }

    /** The pattern in milliseconds (wait, buzz, wait …) and whether it repeats. */
    static long[] pattern(int kind) {
        return kind == SHORT ? new long[]{0, 180} : kind == LONG ? new long[]{0, 700, 500} : new long[]{0, 400, 250, 400};
    }

    @SuppressWarnings("deprecation")
    static void play(Context context, int kind, long lengthMillis) {
        if (kind <= OFF) {
            return;
        }
        try {
            Vibrator v = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
            if (v == null || !v.hasVibrator()) {
                return;
            }
            // without a length nobody would stop a repeating pattern
            int repeat = kind == LONG && lengthMillis > 0 ? 0 : -1;
            AudioAttributes alarm = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
            if (Build.VERSION.SDK_INT >= 26) {
                v.vibrate(VibrationEffect.createWaveform(pattern(kind), repeat), alarm);
            } else {
                v.vibrate(pattern(kind), repeat, alarm);
            }
        } catch (RuntimeException ignored) {
            // no vibration is better than a crash
        }
    }

    static void stop(Context context) {
        try {
            Vibrator v = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
            if (v != null) {
                v.cancel();
            }
        } catch (RuntimeException ignored) {
            // nothing to stop
        }
    }
}
