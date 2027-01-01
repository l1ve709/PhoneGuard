package com.ediz.koruma;

import android.content.Context;
import android.util.Base64;
import android.util.Log;

import java.nio.charset.StandardCharsets;
import java.util.TreeSet;

/** The one-time codes this phone accepts, and the key of the phone it controls. Keys are stored encrypted. */
final class Codes {
    /** Key for commands to this phone. */
    static final String OWN = "otp_key";
    /** Key of the other phone, used by {@link RemoteActivity}. */
    static final String REMOTE = "remote_key";
    private static final String USED = "otp_used";
    private static final int KEEP_USED = 200;
    /** Networks keep undelivered messages for a few days. */
    private static final long MAX_DELAY_MS = 7 * 24 * 60 * 60 * 1000L;

    private Codes() { }

    static boolean has(Context c, String which) { return !Prefs.getString(c, which).isEmpty(); }

    static String key(Context c, String which) {
        try {
            return new String(Crypto.decrypt(Base64.decode(Prefs.getString(c, which), Base64.NO_WRAP)),
                    StandardCharsets.UTF_8);
        } catch (Exception e) {
            Log.w("PhoneGuard", "Key not available", e);
            return null;
        }
    }

    static void save(Context c, String which, String key) throws Exception {
        Prefs.setString(c, which, Base64.encodeToString(
                Crypto.encrypt(key.getBytes(StandardCharsets.UTF_8)), Base64.NO_WRAP));
    }

    static void delete(Context c) {
        Prefs.setString(c, OWN, "");
        Prefs.setString(c, USED, "");
        Prefs.set(c, Prefs.CODES_ONLY, false);
    }

    /** Whether the PIN is no longer accepted by SMS. A lost key must not lock the owner out, so then it still is. */
    static boolean required(Context c) { return Prefs.on(c, Prefs.CODES_ONLY) && has(c, OWN) && key(c, OWN) != null; }

    /**
     * Checks a code and makes sure that it cannot be used again. The network's time of sending counts as well:
     * a phone that was switched off receives its messages late.
     */
    static synchronized boolean accept(Context c, String code, long sentAt) {
        if (!has(c, OWN)) return false;
        String key = key(c, OWN);
        if (key == null) return false;
        TreeSet<Long> used = new TreeSet<>();
        for (String s : Prefs.getString(c, USED).split(",")) if (!s.isEmpty()) used.add(Long.parseLong(s));
        long now = System.currentTimeMillis();
        long step = OneTimeCode.find(key, code, now, used);
        if (step < 0 && sentAt < now && sentAt > now - MAX_DELAY_MS) step = OneTimeCode.find(key, code, sentAt, used);
        if (step < 0) return false;
        used.add(step);
        while (used.size() > KEEP_USED) used.pollFirst();
        StringBuilder s = new StringBuilder();
        for (long u : used) s.append(s.length() == 0 ? "" : ",").append(u);
        Prefs.setString(c, USED, s.toString());
        Prefs.set(c, Prefs.CODES_CHECKED, true);
        return true;
    }
}
