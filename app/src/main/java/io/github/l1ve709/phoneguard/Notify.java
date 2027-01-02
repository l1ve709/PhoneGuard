package io.github.l1ve709.phoneguard;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

public class Notify {
    static final String CH_SERVICE = "koruma_service";
    static final String CH_ALERT = "koruma_alert";
    static final int ID_GUARD = 1001;
    static final int ID_SIREN = 1002;

    static void channels(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(CH_SERVICE, c.getString(R.string.ch_service_name),
                NotificationManager.IMPORTANCE_LOW));
        NotificationChannel a = new NotificationChannel(CH_ALERT, c.getString(R.string.ch_alert_name),
                NotificationManager.IMPORTANCE_HIGH);
        a.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        a.setSound(null, null); // the siren itself is loud enough
        nm.createNotificationChannel(a);
    }

    static Notification guard(Context c) {
        return new Notification.Builder(c, CH_SERVICE)
                .setSmallIcon(R.drawable.ic_shield_small)
                .setContentTitle(c.getString(R.string.app_name))
                .setContentText(c.getString(R.string.notif_guard))
                .setContentIntent(open(c, MainActivity.class))
                .setOngoing(true)
                .build();
    }

    static Notification siren(Context c) {
        PendingIntent pi = open(c, AlarmActivity.class);
        return new Notification.Builder(c, CH_ALERT)
                .setSmallIcon(R.drawable.ic_shield_small)
                .setContentTitle(c.getString(R.string.alarm_title_big))
                .setContentText(c.getString(R.string.alarm_hint))
                .setCategory(Notification.CATEGORY_ALARM)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setContentIntent(pi)
                .setFullScreenIntent(pi, true)
                .setOngoing(true)
                .build();
    }

    static final String FROM_NOTIFICATION = "from_notification";

    private static PendingIntent open(Context c, Class<?> activity) {
        return PendingIntent.getActivity(c, activity.hashCode(),
                new Intent(c, activity).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra(FROM_NOTIFICATION, true),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
