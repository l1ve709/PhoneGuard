package io.github.l1ve709.phoneguard;

import android.content.Context;

/** Reports an incident through every configured channel. */
final class Alerts {
    private Alerts() { }

    /** Records the event and reports it on the channels chosen for it. */
    static void raise(Context c, AlertType type, String text) {
        if (type.sms(c)) text(c, text);
        record(c, text, null, type.chat(c));
    }

    /** Adds the position to an alert. By SMS this is a second message, which can be switched off. */
    static void position(Context c, AlertType type, String text) {
        if (type.sms(c) && Prefs.on(c, Prefs.SMS_LOCATION)) text(c, text);
        record(c, text, null, type.chat(c));
    }

    /** The user's own test goes everywhere, whatever the settings are. */
    static void test(Context c, String text) {
        text(c, text);
        record(c, text, null, true);
    }

    private static void text(Context c, String text) {
        for (String n : Prefs.trusted(c)) SmsSender.send(c, n, text);
    }

    /** Records the event and, if wanted, forwards it to the connected chats. */
    static void record(Context c, String text, byte[] jpeg, boolean chats) {
        Context app = c.getApplicationContext();
        Chat.IO.execute(() -> {
            EventLog.add(app, text, jpeg, chats);
            Chat.flushAll(app);
        });
    }
}
