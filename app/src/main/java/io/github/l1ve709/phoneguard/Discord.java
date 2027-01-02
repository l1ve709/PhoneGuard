package io.github.l1ve709.phoneguard;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Talks to the owner in the bot's direct messages, where Discord shows bots the text without extra permissions. */
final class Discord extends Chat {
    private static final String API = "https://discord.com/api/v10";
    private static final String CHANNEL = "dc_channel";
    private static final String LAST = "dc_last";

    Discord() { super("dc", "Discord"); }

    @Override boolean validToken(String s) { return s.matches("[A-Za-z0-9_-]{20,}\\.[A-Za-z0-9_-]{5,}\\.[A-Za-z0-9_-]{20,}"); }
    @Override boolean validOwner(String s) { return s.matches("\\d{17,20}"); }

    private String auth(Context c) throws Exception { return "Bot " + token(c); }
    private String messages(Context c) { return API + "/channels/" + Prefs.getString(c, CHANNEL) + "/messages"; }

    @Override
    void connect(Context c) throws Exception {
        String dm = postJson(API + "/users/@me/channels", auth(c), new JSONObject().put("recipient_id", owner(c)));
        Prefs.setString(c, CHANNEL, new JSONObject(dm).getString("id"));
        JSONArray last = new JSONArray(request(messages(c) + "?limit=1", auth(c), null, null));
        Prefs.setString(c, LAST, last.length() == 0 ? "0" : last.getJSONObject(0).getString("id"));
    }

    @Override
    void send(Context c, String text, byte[] jpeg) throws Exception {
        JSONObject m = new JSONObject().put("content", limit(text, 1900))
                .put("allowed_mentions", new JSONObject().put("parse", new JSONArray()));
        if (jpeg == null) postJson(messages(c), auth(c), m);
        else postPhoto(messages(c), auth(c), "files[0]", jpeg, "payload_json", m.toString());
    }

    @Override
    List<String> poll(Context c) throws Exception {
        List<String> out = new ArrayList<>();
        JSONArray a = new JSONArray(request(messages(c) + "?limit=50&after=" + Prefs.getString(c, LAST), auth(c), null, null));
        for (int i = a.length() - 1; i >= 0; i--) { // newest first
            JSONObject m = a.getJSONObject(i);
            Prefs.setString(c, LAST, m.getString("id"));
            if (owner(c).equals(m.getJSONObject("author").getString("id"))) out.add(m.optString("content"));
        }
        return out;
    }
}
