package io.github.l1ve709.phoneguard;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Salted PBKDF2 hashing, so the PIN itself is never stored. */
public final class PinHasher {
    public static final int MIN_LENGTH = 6;
    public static final int MAX_LENGTH = 12;
    private static final int ITERATIONS = 60000;

    private PinHasher() { }

    public static String hash(String pin) {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        return ITERATIONS + ":" + hex(salt) + ":" + hex(derive(pin, salt, ITERATIONS));
    }

    public static boolean matches(String pin, String stored) {
        if (pin == null || pin.isEmpty() || stored == null) return false;
        String[] p = stored.split(":");
        if (p.length != 3) return false;
        byte[] actual = derive(pin, unhex(p[1]), Integer.parseInt(p[0]));
        return MessageDigest.isEqual(actual, unhex(p[2]));
    }

    /** Repeated digits, simple sequences and repeated pairs or triples are the first guesses anyone makes. */
    public static boolean isWeak(String pin) {
        for (int step = -1; step <= 1; step++) {
            boolean all = true;
            for (int i = 1; i < pin.length() && all; i++) all = (pin.charAt(i) - pin.charAt(i - 1) - step + 10) % 10 == 0;
            if (all) return true;
        }
        for (int n = 2; n <= 3; n++) {
            boolean all = true;
            for (int i = n; i < pin.length() && all; i++) all = pin.charAt(i) == pin.charAt(i - n);
            if (all) return true;
        }
        return false;
    }

    private static byte[] derive(String pin, byte[] salt, int iterations) {
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(new PBEKeySpec(pin.toCharArray(), salt, iterations, 256)).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String hex(byte[] b) {
        StringBuilder s = new StringBuilder();
        for (byte x : b) s.append(Character.forDigit((x >> 4) & 15, 16)).append(Character.forDigit(x & 15, 16));
        return s.toString();
    }

    private static byte[] unhex(String s) {
        byte[] b = new byte[s.length() / 2];
        for (int i = 0; i < b.length; i++) b[i] = (byte) Integer.parseInt(s.substring(2 * i, 2 * i + 2), 16);
        return b;
    }
}
