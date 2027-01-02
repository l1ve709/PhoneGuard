package io.github.l1ve709.phoneguard;

import android.content.Context;
import android.telephony.PhoneNumberUtils;
import android.telephony.TelephonyManager;

import java.util.Locale;

/** Completes phone numbers with the country code of the SIM card, the network or the phone's region. */
final class Numbers {
    private Numbers() { }

    static String country(Context c) {
        TelephonyManager tm = c.getSystemService(TelephonyManager.class);
        for (String s : new String[]{tm.getSimCountryIso(), tm.getNetworkCountryIso(), Locale.getDefault().getCountry()}) {
            if (s != null && s.length() == 2) return s.toUpperCase(Locale.ROOT);
        }
        return "US";
    }

    /** Returns the international form, or the cleaned-up input if it is not a number known to Android. */
    static String normalize(Context c, String raw) {
        String n = clean(raw);
        String iso = country(c);
        String e = PhoneNumberUtils.formatNumberToE164(n, iso);
        // A number typed with its country code but without the plus sign
        if (e == null && !n.startsWith("+")) e = PhoneNumberUtils.formatNumberToE164("+" + n, iso);
        return e != null ? e : n;
    }

    static String clean(String raw) {
        String n = raw.replaceAll("[^+\\d]", "");
        return n.startsWith("00") ? "+" + n.substring(2) : n;
    }

    static boolean plausible(String n) { return n.matches("\\+?\\d{5,15}"); }

    /** Adds the flag, if the country is clear from the number. */
    static String pretty(String number) {
        String iso = Countries.of(number);
        return iso == null ? number : Countries.flag(iso) + " " + number;
    }
}
