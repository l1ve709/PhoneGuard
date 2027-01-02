package io.github.l1ve709.phoneguard;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

final class Telegram extends Chat {
    private static final String LAST = "tg_last";

    Telegram() { super("tg", "Telegram"); }

    @Override boolean validToken(String s) { return s.matches("\\d{5,}:[A-Za-z0-9_-]{30,}"); }
    @Override boolean validOwner(String s) { return s.matches("-?\\d{4,}"); }

    private String url(Context c, String method) throws Exception {
        return "https://api.telegram.org/bot" + token(c) + "/" + method;
    }

    @Override
    void connect(Context c) throws Exception {
        JSONArray last = updates(c, -1);
        Prefs.setLong(c, LAST, last.length() == 0 ? 0 : last.getJSONObject(last.length() - 1).getLong("update_id"));
    }

    private JSONArray updates(Context c, long offset) throws Exception {
        return new JSONObject(request(url(c, "getUpdates?timeout=0&offset=" + offset), null, null, null))
                .getJSONArray("result");
    }

    @Override
    void send(Context c, String text, byte[] jpeg) throws Exception {
        if (jpeg == null) {
            postJson(url(c, "sendMessage"), null,
                    new JSONObject().put("chat_id", owner(c)).put("text", limit(text, 4000)));
        } else {
            postPhoto(url(c, "sendPhoto"), null, "photo", jpeg, "chat_id", owner(c), "caption", limit(text, 1000));
        }
    }

    @Override
    List<String> poll(Context c) throws Exception {
        List<String> out = new ArrayList<>();
        // In a group anyone could write, so commands are only taken from a private chat
        if (owner(c).startsWith("-")) return out;
        JSONArray a = updates(c, Prefs.getLong(c, LAST) + 1);
        for (int i = 0; i < a.length(); i++) {
            JSONObject u = a.getJSONObject(i);
            Prefs.setLong(c, LAST, u.getLong("update_id"));
            JSONObject m = u.optJSONObject("message");
            if (m == null || m.optJSONObject("from") == null) continue;
            if (owner(c).equals(m.getJSONObject("from").optString("id"))
                    && owner(c).equals(m.getJSONObject("chat").optString("id"))) out.add(m.optString("text"));
        }
        return out;
    }
}
