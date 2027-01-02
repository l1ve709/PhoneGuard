package io.github.l1ve709.phoneguard;

import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Locale;
import java.util.Set;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** Time-based one-time codes (RFC 6238: SHA-1, 6 digits, 30 seconds), as authenticator apps show them. */
public final class OneTimeCode {
    static final long STEP_MS = 30000;
    /** In steps. Writing and sending takes a while, clocks differ, and several commands in a row use later codes. */
    private static final int PAST = 10, FUTURE = 8;
    private static final String ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";

    private OneTimeCode() { }

    /** 80 random bits as 16 letters and digits, which can still be typed by hand. */
    public static String newKey() {
        SecureRandom r = new SecureRandom();
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < 16; i++) s.append(ALPHABET.charAt(r.nextInt(32)));
        return s.toString();
    }

    /** Accepts a typed key or the content of an authenticator QR code. Returns null if it is neither. */
    public static String parseKey(String text) {
        String s = text.trim();
        if (s.toLowerCase(Locale.ROOT).startsWith("otpauth://")) {
            int i = s.indexOf("secret=");
            if (i < 0) return null;
            s = s.substring(i + 7).split("&")[0];
        }
        s = s.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
        return s.matches("[A-Z2-7]{16,64}") ? s : null;
    }

    public static String uri(String key, String device) {
        String name = device.replaceAll("[^A-Za-z0-9]+", "%20");
        return "otpauth://totp/PhoneGuard:" + name + "?secret=" + key + "&issuer=PhoneGuard";
    }

    public static String at(String key, long step) {
        try {
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(decode(key), "HmacSHA1"));
            byte[] msg = new byte[8];
            for (int i = 7; i >= 0; i--, step >>= 8) msg[i] = (byte) step;
            byte[] h = mac.doFinal(msg);
            int o = h[19] & 15;
            int n = (h[o] & 127) << 24 | (h[o + 1] & 255) << 16 | (h[o + 2] & 255) << 8 | h[o + 3] & 255;
            return String.format(Locale.ROOT, "%06d", n % 1000000);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Finds the unused time step a code belongs to, or returns -1. */
    public static long find(String key, String code, long timeMs, Set<Long> used) {
        if (code.length() != 6) return -1;
        long now = timeMs / STEP_MS;
        for (long s = now - PAST; s <= now + FUTURE; s++) {
            if (!used.contains(s) && at(key, s).equals(code)) return s;
        }
        return -1;
    }

    /** The step for the next message, so that several commands in a row get different codes. -1: wait a little. */
    public static long next(long timeMs, long last) {
        long now = timeMs / STEP_MS, s = Math.max(now, last + 1);
        // A much later step can only come from a clock that was wrong before
        if (s > now + 1000) return now;
        return s > now + FUTURE - 2 ? -1 : s;
    }

    private static byte[] decode(String key) {
        byte[] out = new byte[key.length() * 5 / 8];
        int bits = 0, n = 0, pos = 0;
        for (char c : key.toCharArray()) {
            bits = bits << 5 | ALPHABET.indexOf(c);
            n += 5;
            if (n >= 8) {
                n -= 8;
                out[pos++] = (byte) (bits >> n);
                bits &= (1 << n) - 1;
            }
        }
        return out;
    }
}
