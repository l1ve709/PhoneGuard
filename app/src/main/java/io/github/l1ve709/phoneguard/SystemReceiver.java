package io.github.l1ve709.phoneguard;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Starts protection after a boot or an update, and forwards tracking alarms. */
public class SystemReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        Prefs.migrate(c);
        if (!Prefs.hasPin(c)) return;
        switch (String.valueOf(i.getAction())) {
            case GuardService.CHAT_TICK:
                GuardService.run(c, GuardService.CHAT_TICK, null);
                break;
            case GuardService.TRACK_TICK:
                GuardService.run(c, GuardService.TRACK_TICK, null);
                break;
            case Intent.ACTION_LOCKED_BOOT_COMPLETED:
                GuardService.run(c, GuardService.REBOOTED, null);
                break;
            case Intent.ACTION_BOOT_COMPLETED:
                // Already reported before the unlock, unless the phone did not send the locked event
                GuardService.run(c, GuardService.isRunning() ? GuardService.REFRESH : GuardService.REBOOTED, null);
                break;
            case Intent.ACTION_MY_PACKAGE_REPLACED:
                GuardService.run(c, GuardService.REFRESH, null);
                break;
            default:
                break;
        }
    }
}
