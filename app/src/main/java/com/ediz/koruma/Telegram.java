package com.ediz.koruma;

import android.content.Context;
import android.os.Build;
import android.util.Base64;
import android.util.Log;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.DateFormat;
import java.util.Date;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Optional delivery of incidents through the user's own Telegram bot. */
final class Telegram {
    /** Runs all event storage and network work, one job at a time. */
    static final ExecutorService IO = Executors.newSingleThreadExecutor();

    private static final String TOKEN = "tg_token";
    private static final String CHAT = "tg_chat";

    /** The request itself is not acceptable, so repeating it is pointless. */
    private static final class RejectedException extends IOException { }

    private Telegram() { }

    static boolean validToken(String s) { return s.matches("\\d{5,}:[A-Za-z0-9_-]{30,}"); }
    static boolean validChat(String s) { return s.matches("-?\\d{4,}"); }

    static boolean enabled(Context c) { return !Prefs.getString(c, TOKEN).isEmpty(); }
    static String chat(Context c) { return Prefs.getString(c, CHAT); }

    static void configure(Context c, String token, String chat) throws Exception {
        String enc = Base64.encodeToString(Crypto.encrypt(token.getBytes(StandardCharsets.UTF_8)), Base64.NO_WRAP);
        // Do not send the history that was collected before Telegram was set up
        for (EventLog.Event e : EventLog.all(c)) if (!e.delivered) EventLog.markDelivered(c, e);
        Prefs.setString(c, CHAT, chat);
        Prefs.setString(c, TOKEN, enc);
    }

    static void disable(Context c) {
        Prefs.setString(c, TOKEN, "");
        Prefs.setString(c, CHAT, "");
    }

    /** Sends everything not delivered yet, oldest first. Call on the IO executor. */
    static void flush(Context c) {
        if (!enabled(c)) return;
        List<EventLog.Event> events = EventLog.all(c);
        for (int i = events.size() - 1; i >= 0; i--) {
            EventLog.Event e = events.get(i);
            if (e.delivered) continue;
            String text = Build.MODEL + " · " + DateFormat.getDateTimeInstance().format(new Date(e.id)) + "\n" + e.text;
            try {
                send(c, text, e.photo ? EventLog.photo(c, e.id) : null);
            } catch (RejectedException ex) {
                // Would fail every time; it must not hold up the alerts behind it
                Log.w("PhoneGuard", "Telegram rejected an event");
            } catch (Exception ex) {
                // Retried on the next event or when the connection returns
                Log.w("PhoneGuard", "Telegram delivery failed: " + ex.getClass().getSimpleName());
                return;
            }
            EventLog.markDelivered(c, e);
        }
    }

    static void send(Context c, String text, byte[] jpeg) throws Exception {
        String token = new String(Crypto.decrypt(Base64.decode(Prefs.getString(c, TOKEN), Base64.NO_WRAP)),
                StandardCharsets.UTF_8);
        if (jpeg == null) {
            byte[] body = new JSONObject().put("chat_id", chat(c)).put("text", text).toString()
                    .getBytes(StandardCharsets.UTF_8);
            post(token, "sendMessage", "application/json; charset=utf-8", body);
            return;
        }
        String b = "phoneguard" + System.nanoTime();
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        field(o, b, "chat_id", chat(c));
        field(o, b, "caption", text.length() > 1000 ? text.substring(0, 1000) : text);
        o.write(("--" + b + "\r\nContent-Disposition: form-data; name=\"photo\"; filename=\"photo.jpg\"\r\n"
                + "Content-Type: image/jpeg\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        o.write(jpeg);
        o.write(("\r\n--" + b + "--\r\n").getBytes(StandardCharsets.UTF_8));
        post(token, "sendPhoto", "multipart/form-data; boundary=" + b, o.toByteArray());
    }

    private static void field(OutputStream o, String boundary, String name, String value) throws IOException {
        o.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"" + name + "\"\r\n\r\n" + value + "\r\n")
                .getBytes(StandardCharsets.UTF_8));
    }

    private static void post(String token, String method, String type, byte[] body) throws IOException {
        HttpURLConnection h = (HttpURLConnection)
                new URL("https://api.telegram.org/bot" + token + "/" + method).openConnection();
        try {
            h.setConnectTimeout(15000);
            h.setReadTimeout(30000);
            h.setDoOutput(true);
            h.setRequestProperty("Content-Type", type);
            h.setFixedLengthStreamingMode(body.length);
            try (OutputStream o = h.getOutputStream()) { o.write(body); }
            int code = h.getResponseCode();
            if (code == 400 || code == 413) throw new RejectedException();
            if (code != 200) throw new IOException("HTTP " + code);
            try (InputStream in = h.getInputStream()) { while (in.read() >= 0) { /* drain */ } }
        } finally {
            h.disconnect();
        }
    }
}
