package com.local.persianplanner;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

/** Plays a reminder sound on the alarm stream at the volume chosen in Settings (at most 20 seconds). */
final class SoundPlayer {
    private static MediaPlayer current;

    private SoundPlayer() {
    }

    static synchronized void play(Context context, Uri uri, int volumePercent) {
        stop();
        if (uri == null || volumePercent <= 0) {
            return;
        }
        try {
            MediaPlayer player = new MediaPlayer();
            if (Build.VERSION.SDK_INT >= 21) {
                player.setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build());
            } else {
                player.setAudioStreamType(AudioManager.STREAM_ALARM);
            }
            try {
                player.setDataSource(context.getApplicationContext(), uri);
            } catch (Exception badUri) {
                player.reset();
                if (Build.VERSION.SDK_INT >= 21) {
                    player.setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build());
                }
                player.setDataSource(context.getApplicationContext(),
                        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION));
            }
            float v = volumePercent / 100f;
            // a gentle curve: 50% on the slider sounds about half as loud
            v = v * v;
            player.setVolume(v, v);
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
            }, 20000);
        } catch (Exception ignored) {
            // no sound is better than a crash in the alarm receiver
        }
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
