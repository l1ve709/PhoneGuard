package io.github.l1ve709.phoneguard;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.PowerManager;

import java.util.ArrayList;
import java.util.List;

/** Everything the user has to allow, each with the reason why. */
enum SetupStep {
    SMS(R.string.st_sms, R.string.st_sms_why, Manifest.permission.RECEIVE_SMS, Manifest.permission.SEND_SMS),
    LOCATION(R.string.st_location, R.string.st_location_why,
            Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
    BACKGROUND(R.string.st_background, R.string.st_background_why, "android.permission.ACCESS_BACKGROUND_LOCATION"),
    PHONE(R.string.st_phone, R.string.st_phone_why, Manifest.permission.READ_PHONE_STATE),
    CAMERA(R.string.st_camera, R.string.st_camera_why, Manifest.permission.CAMERA),
    NOTIFICATIONS(R.string.st_notifications, R.string.st_notifications_why, "android.permission.POST_NOTIFICATIONS"),
    ADMIN(R.string.st_admin, R.string.st_admin_why),
    BATTERY(R.string.st_battery, R.string.st_battery_why);

    final int title;
    final int why;
    final String[] permissions;

    SetupStep(int title, int why, String... permissions) {
        this.title = title;
        this.why = why;
        this.permissions = permissions;
    }

    private boolean needed() {
        if (this == BACKGROUND) return Build.VERSION.SDK_INT >= 29;
        return this != NOTIFICATIONS || Build.VERSION.SDK_INT >= 33;
    }

    boolean done(Context c) {
        if (this == ADMIN) return AdminReceiver.isActive(c);
        if (this == BATTERY) {
            return c.getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(c.getPackageName());
        }
        for (String p : permissions) if (c.checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) return false;
        return true;
    }

    static List<SetupStep> all() {
        List<SetupStep> l = new ArrayList<>();
        for (SetupStep s : values()) if (s.needed()) l.add(s);
        return l;
    }

    static int missing(Context c) {
        int n = 0;
        for (SetupStep s : all()) if (!s.done(c)) n++;
        return n;
    }
}
