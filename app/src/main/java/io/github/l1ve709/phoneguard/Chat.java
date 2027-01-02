package io.github.l1ve709.phoneguard;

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

/** An optional messenger that delivers incidents and accepts commands through the user's own bot. */
abstract class Chat {
    /** Runs all event storage and network work, one job at a time. */
    static final ExecutorService IO = Executors.newSingleThreadExecutor();

    static final Chat TELEGRAM = new Telegram();
    static final Chat DISCORD = new Discord();
    static final Chat[] ALL = {TELEGRAM, DISCORD};

    /** The request itself is not acceptable, so repeating it is pointless. */
    static final class RejectedException extends IOException {
        RejectedException(int code) { super("HTTP " + code); }
    }

    final String id;
    final String name;

    Chat(String id, String name) {
        this.id = id;
        this.name = name;
    }

    abstract boolean validToken(String s);
    abstract boolean validOwner(String s);
    /** Prepares a new connection: finds the conversation and skips messages sent before now. */
    abstract void connect(Context c) throws Exception;
    abstract void send(Context c, String text, byte[] jpeg) throws Exception;
    /** Returns new messages written by the owner, oldest first. */
    abstract List<String> poll(Context c) throws Exception;

    boolean enabled(Context c) { return !Prefs.getString(c, id + "_token").isEmpty(); }
    String owner(Context c) { return Prefs.getString(c, id + "_chat"); }
    String error(Context c) { return Prefs.getString(c, id + "_error"); }

    String token(Context c) throws Exception {
        return new String(Crypto.decrypt(Base64.decode(Prefs.getString(c, id + "_token"), Base64.NO_WRAP)),
                StandardCharsets.UTF_8);
    }

    /** Saves the details and sends a test message; the connection stays off if that fails. */
    void configure(Context c, String token, String owner, String test) throws Exception {
        try {
            String enc = Base64.encodeToString(Crypto.encrypt(token.getBytes(StandardCharsets.UTF_8)), Base64.NO_WRAP);
            // Do not send the history that was collected before this connection existed
            for (EventLog.Event e : EventLog.all(c)) EventLog.markDelivered(c, e, id);
            Prefs.setString(c, id + "_chat", owner);
            Prefs.setString(c, id + "_token", enc);
            connect(c);
            send(c, test, null);
            Prefs.setString(c, id + "_error", "");
        } catch (Exception e) {
            disable(c);
            throw e;
        }
    }

    void disable(Context c) {
        for (String k : new String[]{"_token", "_chat", "_error"}) Prefs.setString(c, id + k, "");
    }

    static Chat byId(String id) {
        for (Chat m : ALL) if (m.id.equals(id)) return m;
        return null;
    }

    static boolean anyEnabled(Context c) {
        for (Chat m : ALL) if (m.enabled(c)) return true;
        return false;
    }

    /** Sends everything not delivered yet to every connection. Call on the IO executor. */
    static void flushAll(Context c) {
        for (Chat m : ALL) if (m.enabled(c)) m.flush(c);
    }

    private void flush(Context c) {
        List<EventLog.Event> events = EventLog.all(c);
        for (int i = events.size() - 1; i >= 0; i--) {
            EventLog.Event e = events.get(i);
            if (e.delivered.contains(id)) continue;
            String text = Build.MODEL + " · " + DateFormat.getDateTimeInstance().format(new Date(e.id)) + "\n" + e.text;
            try {
                send(c, text, e.photo ? EventLog.photo(c, e.id) : null);
                Prefs.setString(c, id + "_error", "");
            } catch (RejectedException ex) {
                // Would fail every time; it must not hold up the alerts behind it
                failed(c, ex);
            } catch (Exception ex) {
                // Retried on the next event or when the connection returns
                failed(c, ex);
                return;
            }
            EventLog.markDelivered(c, e, id);
        }
    }

    void worked(Context c) { if (!error(c).isEmpty()) Prefs.setString(c, id + "_error", ""); }

    void failed(Context c, Exception e) {
        // Messages of other exceptions could contain the address, which includes the Telegram token
        String m = String.valueOf(e.getMessage());
        String s = m.startsWith("HTTP ") ? m : e.getClass().getSimpleName();
        Log.w("PhoneGuard", name + ": " + s);
        Prefs.setString(c, id + "_error", s);
    }

    // --- HTTP ----------------------------------------------------------------------------------

    static String request(String url, String auth, String type, byte[] body) throws IOException {
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        try {
            h.setConnectTimeout(15000);
            h.setReadTimeout(30000);
            h.setRequestProperty("User-Agent", "DiscordBot (https://github.com/l1ve709/PhoneGuard, 2)");
            if (auth != null) h.setRequestProperty("Authorization", auth);
            if (body != null) {
                h.setDoOutput(true);
                h.setRequestProperty("Content-Type", type);
                h.setFixedLengthStreamingMode(body.length);
                try (OutputStream o = h.getOutputStream()) { o.write(body); }
            }
            int code = h.getResponseCode();
            if (code == 400 || code == 413) throw new RejectedException(code);
            if (code / 100 != 2) throw new IOException("HTTP " + code);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            try (InputStream in = h.getInputStream()) {
                byte[] buf = new byte[8192];
                for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
            }
            return out.toString("UTF-8");
        } finally {
            h.disconnect();
        }
    }

    static String postJson(String url, String auth, JSONObject json) throws IOException {
        return request(url, auth, "application/json; charset=utf-8", json.toString().getBytes(StandardCharsets.UTF_8));
    }

    /** Uploads one JPEG together with text fields, given as name and value in turn. */
    static String postPhoto(String url, String auth, String fileField, byte[] jpeg, String... fields) throws IOException {
        String b = "phoneguard" + System.nanoTime();
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        for (int i = 0; i < fields.length; i += 2) {
            o.write(("--" + b + "\r\nContent-Disposition: form-data; name=\"" + fields[i] + "\"\r\n\r\n" + fields[i + 1]
                    + "\r\n").getBytes(StandardCharsets.UTF_8));
        }
        o.write(("--" + b + "\r\nContent-Disposition: form-data; name=\"" + fileField + "\"; filename=\"photo.jpg\"\r\n"
                + "Content-Type: image/jpeg\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        o.write(jpeg);
        o.write(("\r\n--" + b + "--\r\n").getBytes(StandardCharsets.UTF_8));
        return request(url, auth, "multipart/form-data; boundary=" + b, o.toByteArray());
    }

    static String limit(String s, int max) { return s.length() > max ? s.substring(0, max) : s; }
}
