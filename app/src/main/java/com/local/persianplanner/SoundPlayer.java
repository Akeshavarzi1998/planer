package com.local.persianplanner;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

/**
 * Plays a reminder sound (once, or again and again for the chosen length): on the alarm stream at the volume chosen in
 * Settings, or, with a negative volume, like any notification, so a phone on silent stays silent.
 */
final class SoundPlayer {
    private static MediaPlayer current;

    private SoundPlayer() {
    }

    static void play(Context context, Uri uri, int volumePercent) {
        play(context, uri, volumePercent, false, 20000);
    }

    /** With loop the sound starts again until lengthMillis is over (3.5); without it, once, at most lengthMillis. */
    static synchronized void play(Context context, Uri uri, int volumePercent, boolean loop, long lengthMillis) {
        stop();
        if (uri == null || volumePercent == 0) {
            return;
        }
        try {
            MediaPlayer player = new MediaPlayer();
            player.setAudioAttributes(attributes(volumePercent));
            try {
                player.setDataSource(context.getApplicationContext(), uri);
            } catch (Exception badUri) {
                player.reset();
                player.setAudioAttributes(attributes(volumePercent));
                player.setDataSource(context.getApplicationContext(),
                        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION));
            }
            float v = volumePercent < 0 ? 1f : volumePercent / 100f;
            // a gentle curve: 50% on the slider sounds about half as loud
            v = v * v;
            player.setVolume(v, v);
            player.setLooping(loop);
            player.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                @Override
                public void onCompletion(MediaPlayer mp) {
                    synchronized (SoundPlayer.class) {
                        mp.release();
                        if (current == mp) {
                            current = null;
                        }
                    }
                }
            });
            player.prepare();
            player.start();
            current = player;
            final MediaPlayer started = player;
            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                @Override
                public void run() {
                    synchronized (SoundPlayer.class) {
                        if (current == started) {
                            stop();
                        }
                    }
                }
            }, lengthMillis);
        } catch (Exception ignored) {
            // no sound is better than a crash in the alarm receiver
        }
    }

    private static AudioAttributes attributes(int volumePercent) {
        return new AudioAttributes.Builder()
                .setUsage(volumePercent < 0 ? AudioAttributes.USAGE_NOTIFICATION : AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
    }

    static synchronized void stop() {
        if (current != null) {
            try {
                current.stop();
            } catch (Exception ignored) {
                // already stopped
            }
            current.release();
            current = null;
        }
    }
}
