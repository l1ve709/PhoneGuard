package io.github.l1ve709.phoneguard;

import android.content.Context;
import android.os.UserManager;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Encrypted incident history: one small file per event, plus one per photo. */
final class EventLog {
    private static final String TAG = "PhoneGuard";
    private static final long KEEP_MS = 30L * 24 * 60 * 60 * 1000;
    private static final int KEEP_MAX = 300;
    private static final String PENDING = "pending_events";

    static final class Event {
        long id;
        String text;
        boolean photo;
        /** Ids of the chats that have it. */
        final Set<String> delivered = new HashSet<>();
    }

    private EventLog() { }

    private static File dir(Context c) {
        File d = new File(c.getFilesDir(), "events");
        d.mkdirs();
        return d;
    }

    private static boolean unlocked(Context c) { return c.getSystemService(UserManager.class).isUserUnlocked(); }

    /** chats: whether the connected bots should get it. */
    static synchronized void add(Context c, String text, byte[] jpeg, boolean chats) {
        try {
            if (!unlocked(c)) {
                // The encryption key is unavailable until the first unlock after a reboot
                String s = Prefs.getString(c, PENDING);
                JSONArray a = s.isEmpty() ? new JSONArray() : new JSONArray(s);
                a.put(new JSONObject().put("t", System.currentTimeMillis()).put("x", text).put("q", !chats));
                Prefs.setString(c, PENDING, a.toString());
                return;
            }
            flushPending(c);
            store(c, System.currentTimeMillis(), text, jpeg, chats);
        } catch (Exception e) {
            Log.w(TAG, "Could not record event", e);
        }
    }

    private static void flushPending(Context c) throws Exception {
        String s = Prefs.getString(c, PENDING);
        if (s.isEmpty()) return;
        JSONArray a = new JSONArray(s);
        for (int i = 0; i < a.length(); i++) {
            JSONObject j = a.getJSONObject(i);
            store(c, j.getLong("t"), j.getString("x"), null, !j.optBoolean("q"));
        }
        Prefs.setString(c, PENDING, "");
    }

    private static void store(Context c, long time, String text, byte[] jpeg, boolean chats) throws Exception {
        Event e = new Event();
        e.id = time;
        while (file(c, e.id).exists()) e.id++;
        e.text = text;
        e.photo = jpeg != null;
        if (!chats) for (Chat chat : Chat.ALL) e.delivered.add(chat.id); // nothing left to deliver
        if (jpeg != null) write(photoFile(c, e.id), Crypto.encrypt(jpeg));
        save(c, e);
    }

    private static void save(Context c, Event e) throws Exception {
        String json = new JSONObject().put("x", e.text).put("p", e.photo).put("to", new JSONArray(e.delivered)).toString();
        write(file(c, e.id), Crypto.encrypt(json.getBytes(StandardCharsets.UTF_8)));
    }

    private static File file(Context c, long id) { return new File(dir(c), id + ".ev"); }
    private static File photoFile(Context c, long id) { return new File(dir(c), id + ".photo"); }

    private static void write(File f, byte[] data) throws IOException {
        File tmp = new File(f.getPath() + ".tmp");
        try (FileOutputStream o = new FileOutputStream(tmp)) { o.write(data); }
        if (!tmp.renameTo(f)) throw new IOException("rename failed");
    }

    /** All events, newest first. */
    static synchronized List<Event> all(Context c) {
        List<Event> out = new ArrayList<>();
        if (!unlocked(c)) return out;
        try { flushPending(c); } catch (Exception e) { Log.w(TAG, "Could not store early events", e); }
        File[] files = dir(c).listFiles((d, n) -> n.endsWith(".ev"));
        if (files == null) return out;
        for (File f : files) {
            try {
                JSONObject j = new JSONObject(new String(Crypto.decrypt(Files.readAllBytes(f.toPath())), StandardCharsets.UTF_8));
                Event e = new Event();
                e.id = Long.parseLong(f.getName().replace(".ev", ""));
                e.text = j.getString("x");
                e.photo = j.getBoolean("p");
                JSONArray to = j.optJSONArray("to");
                for (int i = 0; to != null && i < to.length(); i++) e.delivered.add(to.getString(i));
                if (j.optBoolean("d")) e.delivered.add("tg"); // written by the first 2.0 test build
                out.add(e);
            } catch (Exception ex) {
                Log.w(TAG, "Unreadable event " + f.getName(), ex);
            }
        }
        Collections.sort(out, (a, b) -> Long.compare(b.id, a.id));
        return out;
    }

    static synchronized byte[] photo(Context c, long id) {
        try {
            return Crypto.decrypt(Files.readAllBytes(photoFile(c, id).toPath()));
        } catch (Exception e) {
            Log.w(TAG, "Unreadable photo", e);
            return null;
        }
    }

    static synchronized void markDelivered(Context c, Event e, String chat) {
        if (!file(c, e.id).exists()) return; // deleted meanwhile
        e.delivered.add(chat);
        try { save(c, e); } catch (Exception ex) { Log.w(TAG, "Could not update event", ex); }
    }

    static synchronized void purge(Context c) {
        List<Event> events = all(c);
        long limit = System.currentTimeMillis() - KEEP_MS;
        for (int i = 0; i < events.size(); i++) {
            if (i >= KEEP_MAX || events.get(i).id < limit) delete(c, events.get(i));
        }
    }

    static synchronized void clear(Context c) { for (Event e : all(c)) delete(c, e); }

    private static void delete(Context c, Event e) {
        file(c, e.id).delete();
        photoFile(c, e.id).delete();
    }
}
