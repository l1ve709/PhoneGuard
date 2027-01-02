package io.github.l1ve709.phoneguard;

import android.content.Context;
import android.os.SystemClock;

/** Tracks whether the app is unlocked, and slows down PIN guessing on the device. */
final class Session {
    private static final long GRACE_MS = 60000;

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

    /** Minutes until the next PIN is accepted, rounded up. */
    static int waitMinutes(Context c) {
        long now = SystemClock.elapsedRealtime(), start = Prefs.getLong(c, "pin_pause_start");
        if (now < start) Prefs.setLong(c, "pin_pause_start", now); // restarted meanwhile
        return (int) ((PinPause.left(start, Prefs.getLong(c, "pin_pause_length"), now) + 59999) / 60000);
    }

    /** Every third wrong PIN raises an alert and pauses input, longer each time. */
    static Result tryPin(Context c, String pin) {
        if (waitMinutes(c) > 0) return Result.WAIT;
        if (Prefs.checkPin(c, pin)) {
            Prefs.setInt(c, "wrong_pin", 0);
            Prefs.setLong(c, "pin_pause_length", 0);
            return Result.OK;
        }
        int n = Prefs.getInt(c, "wrong_pin") + 1;
        Prefs.setInt(c, "wrong_pin", n);
        if (n % 3 == 0) {
            Prefs.setLong(c, "pin_pause_start", SystemClock.elapsedRealtime());
            Prefs.setLong(c, "pin_pause_length", PinPause.after(n));
            GuardService.run(c, GuardService.INTRUDER, AlertType.WRONG_PIN + " " + c.getString(R.string.sms_intruder_app));
        }
        return Result.WRONG;
    }
}
