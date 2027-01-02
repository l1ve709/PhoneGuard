package io.github.l1ve709.phoneguard;

import android.app.admin.DeviceAdminReceiver;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.UserHandle;

public class AdminReceiver extends DeviceAdminReceiver {

    static boolean isActive(Context c) {
        return c.getSystemService(DevicePolicyManager.class).isAdminActive(new ComponentName(c, AdminReceiver.class));
    }

    @Override
    public CharSequence onDisableRequested(Context c, Intent i) {
        if (Prefs.hasPin(c)) {
            Alerts.raise(c, AlertType.ADMIN_OFF, c.getString(R.string.alert_fmt, c.getString(R.string.evt_admin_off)));
        }
        return c.getString(R.string.admin_disable_warn);
    }

    /** Wrong PIN, pattern or password on the phone's own lock screen. */
    @Override
    public void onPasswordFailed(Context c, Intent i, UserHandle user) {
        if (!Prefs.hasPin(c) || !Prefs.on(c, Prefs.UNLOCK_WATCH)) return;
        int n = c.getSystemService(DevicePolicyManager.class).getCurrentFailedPasswordAttempts();
        if (n > 0 && n % 3 == 0) {
            GuardService.run(c, GuardService.INTRUDER, AlertType.UNLOCK + " " + c.getString(R.string.evt_unlock_failed, n));
        }
    }
}
