package com.ediz.koruma;

import java.text.Normalizer;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Turns an SMS body into a command. Has no Android dependencies so it can be unit tested. */
public final class CommandParser {

    public enum Action { LOCATE, TRACK, UNTRACK, ALARM, STOP, LOCK, WIPE, PHOTO, INFO, HIDE, SHOW, RING, UNKNOWN }

    public static final class Command {
        public final String pin;
        public final Action action;
        public final String arg;

        Command(String pin, Action action, String arg) {
            this.pin = pin;
            this.action = action;
            this.arg = arg;
        }
    }

    private static final Pattern FORMAT = Pattern.compile(
            "(\\d{" + PinHasher.MIN_LENGTH + "," + PinHasher.MAX_LENGTH + "})\\s*([a-z]+)(?:\\s+(.*))?", Pattern.DOTALL);

    private static final Map<String, Action> KEYWORDS = new HashMap<>();

    private static void add(Action a, String... words) {
        for (String w : words) KEYWORDS.put(w, a);
    }

    static {
        add(Action.LOCATE, "locate", "position", "konum");
        add(Action.TRACK, "track", "takip");
        add(Action.UNTRACK, "untrack", "takipdur");
        add(Action.ALARM, "alarm", "siren");
        add(Action.STOP, "stop", "durdur");
        add(Action.LOCK, "lock", "kilit");
        add(Action.WIPE, "wipe", "sil");
        add(Action.PHOTO, "photo", "foto");
        add(Action.INFO, "info", "status", "bilgi");
        add(Action.HIDE, "hide", "gizle");
        add(Action.SHOW, "show", "unhide", "ac");
        add(Action.RING, "ring", "sound", "ses");
    }

    private CommandParser() { }

    /** Returns null when the message does not have the shape of a command. */
    public static Command parse(String body) {
        if (body == null) return null;
        Matcher m = FORMAT.matcher(normalize(body));
        if (!m.matches()) return null;
        Action a = KEYWORDS.get(m.group(2));
        String arg = m.group(3) == null ? "" : m.group(3).trim();
        return new Command(m.group(1), a == null ? Action.UNKNOWN : a, arg);
    }

    /** Lower-cases and strips accents, so that "KİLİT" and "aç" are understood too. */
    private static String normalize(String s) {
        String d = Normalizer.normalize(s.trim(), Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        return d.toLowerCase(Locale.ROOT).replace('ı', 'i');
    }

    /** Tracking interval in minutes, limited so that a typo cannot send an SMS every minute. */
    public static int trackMinutes(String arg) {
        try {
            return Math.max(5, Math.min(120, Integer.parseInt(arg.trim())));
        } catch (NumberFormatException e) {
            return 15;
        }
    }
}
