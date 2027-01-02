package io.github.l1ve709.phoneguard;

import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import com.google.android.material.materialswitch.MaterialSwitch;

/** Set-up of the optional Discord and Telegram bots. */
public class ConnectionsActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        setContentView(R.layout.activity_connections);
        MaterialSwitch sw = findViewById(R.id.swChat);
        sw.setSaveEnabled(false);
        sw.setChecked(Prefs.on(this, Prefs.CHAT_COMMANDS));
        sw.setOnClickListener(v -> {
            Prefs.set(this, Prefs.CHAT_COMMANDS, sw.isChecked());
            GuardService.run(this, GuardService.REFRESH, null);
        });
        bind(Chat.DISCORD, R.id.etDcToken, R.id.etDcOwner, R.id.btnDcSave, R.id.btnDcOff);
        bind(Chat.TELEGRAM, R.id.etTgToken, R.id.etTgOwner, R.id.btnTgSave, R.id.btnTgOff);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void bind(Chat chat, int token, int owner, int save, int off) {
        EditText t = findViewById(token), o = findViewById(owner);
        t.setSaveEnabled(false);
        o.setText(chat.owner(this));
        findViewById(off).setOnClickListener(v -> {
            chat.disable(this);
            o.setText("");
            GuardService.run(this, GuardService.REFRESH, null);
            refresh();
        });
        View button = findViewById(save);
        button.setOnClickListener(v -> {
            String tv = t.getText().toString().trim(), ov = o.getText().toString().trim();
            if (!chat.validToken(tv) || !chat.validOwner(ov)) { toast(R.string.chat_bad); return; }
            button.setEnabled(false);
            Context app = getApplicationContext();
            Chat.IO.execute(() -> {
                boolean ok = false;
                try {
                    chat.configure(app, tv, ov, getString(R.string.test_msg) + "\n\n" + getString(R.string.chat_help));
                    ok = true;
                } catch (Exception e) {
                    chat.failed(app, e);
                }
                boolean success = ok;
                runOnUiThread(() -> {
                    button.setEnabled(true);
                    toast(success ? R.string.chat_ok : R.string.chat_fail);
                    if (success) {
                        t.setText("");
                        GuardService.run(this, GuardService.REFRESH, null);
                    }
                    refresh();
                });
            });
        });
    }

    private void refresh() {
        status(Chat.DISCORD, R.id.tvDcState, R.id.btnDcOff);
        status(Chat.TELEGRAM, R.id.tvTgState, R.id.btnTgOff);
    }

    private void status(Chat chat, int view, int off) {
        boolean on = chat.enabled(this);
        String text = getString(on ? R.string.chat_on : R.string.chat_off);
        String error = chat.error(this);
        if (!error.isEmpty()) text += "\n" + getString(R.string.chat_error, error);
        ((TextView) findViewById(view)).setText(text);
        findViewById(off).setVisibility(on ? View.VISIBLE : View.GONE);
    }
}
