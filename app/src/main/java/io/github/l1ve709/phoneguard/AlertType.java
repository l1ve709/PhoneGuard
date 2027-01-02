package io.github.l1ve709.phoneguard;

import android.content.Context;

/** Everything PhoneGuard reports by itself, and the channels the user wants each of them on. */
enum AlertType {
    SIM(R.string.al_sim),
    SIM_REMOVED(R.string.al_sim_removed),
    UNLOCK(R.string.al_unlock),
    WRONG_PIN(R.string.al_wrong_pin),
    ADMIN_OFF(R.string.al_admin_off),
    CHARGER(R.string.al_charger),
    MOTION(R.string.al_motion),
    LOW_BATTERY(R.string.al_low_battery),
    SHUTDOWN(R.string.al_shutdown),
    REBOOT(R.string.al_reboot);

    final int title;

    AlertType(int title) { this.title = title; }

    String smsKey() { return "sms_" + name(); }
    String chatKey() { return "chat_" + name(); }

    /** Without a SIM card there is nothing to send an SMS with. */
    boolean canSms() { return this != SIM_REMOVED; }

    /** The user's choice for this event, regardless of the main SMS switch. */
    boolean smsChosen(Context c) {
        // Restarts are mostly harmless, so they cost no SMS unless the user asks for it
        boolean def = this != SHUTDOWN && this != REBOOT && before21(c);
        return canSms() && Prefs.on(c, smsKey(), def);
    }

    boolean sms(Context c) { return Prefs.on(c, Prefs.SMS_ALERTS) && smsChosen(c); }

    boolean chat(Context c) { return Prefs.on(c, chatKey(), before21(c)); }

    /** An alert switched off in version 2.0 stays off. */
    private boolean before21(Context c) {
        if (this == SHUTDOWN || this == REBOOT) return Prefs.on(c, Prefs.REBOOT_ALERT);
        return this != LOW_BATTERY || Prefs.on(c, Prefs.LOW_BATTERY);
    }
}
