package com.ediz.koruma;

import android.content.Context;

/** Reports an incident through every configured channel. */
final class Alerts {
    private Alerts() { }

    /** Records the event, texts all trusted numbers and forwards it to Telegram. */
    static void raise(Context c, String text) {
        for (String n : Prefs.trusted(c)) SmsSender.send(c, n, text);
        record(c, text, null);
    }

    /** Records the event and forwards it to Telegram, without spending an SMS. */
    static void record(Context c, String text, byte[] jpeg) {
        Context app = c.getApplicationContext();
        Telegram.IO.execute(() -> {
            EventLog.add(app, text, jpeg);
            Telegram.flush(app);
        });
    }
}
