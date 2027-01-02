package io.github.l1ve709.phoneguard;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Recognises SIM cards by the subscription id Android assigns to each card. The serial number and
 * the phone number cannot be used: apps may not read the first since Android 10, the second is often empty.
 */
final class SimMonitor {
    private SimMonitor() { }

    static boolean permitted(Context c) {
        return c.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED;
    }

    @SuppressLint("MissingPermission") // checked by permitted()
    private static List<SubscriptionInfo> active(Context c) {
        return permitted(c) ? c.getSystemService(SubscriptionManager.class).getActiveSubscriptionInfoList() : null;
    }

    static boolean present(Context c) {
        List<SubscriptionInfo> l = active(c);
        return l != null && !l.isEmpty();
    }

    /** Accepts the SIM cards that are inserted now as belonging to the owner. */
    static void trustCurrent(Context c) {
        Set<String> ids = new HashSet<>();
        List<SubscriptionInfo> l = active(c);
        if (l != null) for (SubscriptionInfo s : l) ids.add(String.valueOf(s.getSubscriptionId()));
        Prefs.setKnownSims(c, ids);
    }

    /** Returns the carrier name of a SIM card that was not seen before, or null. */
    static String findNew(Context c) {
        List<SubscriptionInfo> l = active(c);
        if (l == null || l.isEmpty()) return null;
        Set<String> known = Prefs.knownSims(c);
        boolean first = known.isEmpty();
        String carrier = null;
        for (SubscriptionInfo s : l) {
            if (known.add(String.valueOf(s.getSubscriptionId()))) carrier = String.valueOf(s.getCarrierName());
        }
        if (carrier == null) return null;
        Prefs.setKnownSims(c, known);
        return first ? null : carrier;
    }
}
