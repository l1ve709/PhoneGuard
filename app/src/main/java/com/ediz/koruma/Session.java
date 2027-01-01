package com.ediz.koruma;

import android.content.Context;
import android.os.SystemClock;

/** Tracks whether the app is unlocked, and slows down PIN guessing on the device. */
final class Session {
    private static final long GRACE_MS = 60000;
    private static final long PAUSE_MS = 60000;

    enum Result { OK, WRONG, WAIT }

    private static boolean unlocked;
    private static int visible;
    private static long leftAt;

    private Session() { }

    static void unlock() { unlocked = true; leftAt = SystemClock.elapsedRealtime(); }
    static void lock() { unlocked = false; }

    static boolean isUnlocked() {
        if (unlocked && visible == 0 && SystemClock.elapsedRealtime() - leftAt > GRACE_MS) unlocked = false;
        return unlocked;
    }

    static void started() { isUnlocked(); visible++; }
    static void stopped() { visible--; leftAt = SystemClock.elapsedRealtime(); }
    static boolean isVisible() { return visible > 0; }

    /** Every third wrong PIN raises an alert and pauses input for a minute. */
    static Result tryPin(Context c, String pin) {
        long left = Prefs.getLong(c, "pin_pause_until") - System.currentTimeMillis();
        if (left > 0 && left <= PAUSE_MS) return Result.WAIT;
        if (Prefs.checkPin(c, pin)) {
            Prefs.setInt(c, "wrong_pin", 0);
            return Result.OK;
        }
        int n = Prefs.getInt(c, "wrong_pin") + 1;
        Prefs.setInt(c, "wrong_pin", n);
        if (n % 3 == 0) {
            Prefs.setLong(c, "pin_pause_until", System.currentTimeMillis() + PAUSE_MS);
            GuardService.run(c, GuardService.INTRUDER, AlertType.WRONG_PIN + " " + c.getString(R.string.sms_intruder_app));
        }
        return Result.WRONG;
    }
}
