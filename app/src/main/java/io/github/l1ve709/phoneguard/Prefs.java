package io.github.l1ve709.phoneguard;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.UserManager;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Settings, kept in device-protected storage so alerts also work after a reboot, before the first unlock. */
public class Prefs {
    private static final String FILE = "phoneguard";
    private static final String OLD_FILE = "koruma_prefs";

    static SharedPreferences sp(Context c) {
        return c.createDeviceProtectedStorageContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    /** Takes over the settings of version 1.x and removes its plain-text PIN. Needs an unlocked phone. */
    public static void migrate(Context c) {
        if (!c.getSystemService(UserManager.class).isUserUnlocked()) return;
        SharedPreferences old = c.getSharedPreferences(OLD_FILE, Context.MODE_PRIVATE);
        if (old.getAll().isEmpty()) return;
        String pin = old.getString("pin", "");
        if (!hasPin(c) && pin.matches("\\d{" + PinHasher.MIN_LENGTH + "," + PinHasher.MAX_LENGTH + "}")) {
            setPin(c, pin);
            setTrusted(c, splitNumbers(old.getString("trusted", "")));
            set(c, REBOOT_ALERT, old.getBoolean("reboot_alert", true));
        }
        c.deleteSharedPreferences(OLD_FILE);
    }

    public static boolean hasPin(Context c) { return sp(c).contains("pin_hash"); }
    public static void setPin(Context c, String pin) { sp(c).edit().putString("pin_hash", PinHasher.hash(pin)).apply(); }
    public static boolean checkPin(Context c, String pin) {
        return PinHasher.matches(pin, sp(c).getString("pin_hash", null));
    }

    /** Trusted numbers, at most three. */
    public static List<String> trusted(Context c) { return splitNumbers(sp(c).getString("trusted", "")); }
    public static void setTrusted(Context c, List<String> v) {
        sp(c).edit().putString("trusted", String.join(", ", v)).apply();
    }
    public static List<String> splitNumbers(String s) {
        List<String> out = new ArrayList<>();
        for (String n : s.split("[,;\\n]")) {
            String t = n.replaceAll("[\\s()-]", "");
            if (!t.isEmpty() && !out.contains(t)) out.add(t);
        }
        return out;
    }

    public static Set<String> knownSims(Context c) { return new HashSet<>(sp(c).getStringSet("sims", new HashSet<>())); }
    public static void setKnownSims(Context c, Set<String> v) { sp(c).edit().putStringSet("sims", v).apply(); }

    public static final String SMS_ALERTS = "sms_alerts";
    public static final String SMS_LOCATION = "sms_location";
    /** This and the next one were replaced by {@link AlertType} in 2.1 and only provide its defaults. */
    public static final String REBOOT_ALERT = "reboot_alert";
    public static final String LOW_BATTERY = "low_battery";
    public static final String UNLOCK_WATCH = "unlock_watch";
    public static final String TRUSTED_ONLY = "trusted_only";
    /** Accept only one-time codes by SMS, no longer the PIN. Possible once a code has been checked. */
    static final String CODES_ONLY = "codes_only";
    static final String CODES_CHECKED = "codes_checked";
    public static final String CHAT_COMMANDS = "chat_commands";
    public static final String ARM_CHARGER = "arm_charger";
    public static final String ARM_MOTION = "arm_motion";

    public static boolean on(Context c, String key) {
        boolean def = REBOOT_ALERT.equals(key) || LOW_BATTERY.equals(key) || UNLOCK_WATCH.equals(key)
                || CHAT_COMMANDS.equals(key) || SMS_ALERTS.equals(key) || SMS_LOCATION.equals(key);
        return on(c, key, def);
    }
    static boolean on(Context c, String key, boolean def) { return sp(c).getBoolean(key, def); }
    public static void set(Context c, String key, boolean v) { sp(c).edit().putBoolean(key, v).apply(); }

    public static int getInt(Context c, String key) { return sp(c).getInt(key, 0); }
    public static void setInt(Context c, String key, int v) { sp(c).edit().putInt(key, v).apply(); }
    public static long getLong(Context c, String key) { return sp(c).getLong(key, 0); }
    public static void setLong(Context c, String key, long v) { sp(c).edit().putLong(key, v).apply(); }
    public static String getString(Context c, String key) { return sp(c).getString(key, ""); }
    public static void setString(Context c, String key, String v) { sp(c).edit().putString(key, v).apply(); }
}
