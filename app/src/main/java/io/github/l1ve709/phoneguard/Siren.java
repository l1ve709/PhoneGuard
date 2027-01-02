package io.github.l1ve709.phoneguard;

import android.app.NotificationManager;
import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.net.Uri;
import android.util.Log;

/** Loops the siren on the alarm stream, which is audible in silent mode. */
final class Siren {
    private static MediaPlayer player;
    private static int oldVolume;

    /** Closes the siren screen, wherever the siren was stopped from. */
    static Runnable onStopped;

    private Siren() { }

    static boolean isOn() { return player != null; }

    static void start(Context c) {
        if (player != null) return;
        AudioManager am = c.getSystemService(AudioManager.class);
        oldVolume = am.getStreamVolume(AudioManager.STREAM_ALARM);
        try {
            am.setStreamVolume(AudioManager.STREAM_ALARM, am.getStreamMaxVolume(AudioManager.STREAM_ALARM), 0);
        } catch (SecurityException e) {
            Log.w("PhoneGuard", "Do Not Disturb prevents changing the volume");
        }
        try {
            player = new MediaPlayer();
            player.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
            player.setDataSource(c, Uri.parse("android.resource://" + c.getPackageName() + "/" + R.raw.alarm));
            player.setLooping(true);
            player.setWakeMode(c, android.os.PowerManager.PARTIAL_WAKE_LOCK);
            player.prepare();
            player.start();
        } catch (Exception e) {
            Log.e("PhoneGuard", "Siren failed", e);
        }
        c.getSystemService(NotificationManager.class).notify(Notify.ID_SIREN, Notify.siren(c));
    }

    static void stop(Context c) {
        if (player == null) return;
        player.release();
        player = null;
        try {
            c.getSystemService(AudioManager.class).setStreamVolume(AudioManager.STREAM_ALARM, oldVolume, 0);
        } catch (SecurityException ignored) { }
        c.getSystemService(NotificationManager.class).cancel(Notify.ID_SIREN);
        if (onStopped != null) onStopped.run();
    }
}
