package io.github.l1ve709.phoneguard;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.materialswitch.MaterialSwitch;

/** Which event is reported by SMS, and which to the connected bots. */
public class AlertSettingsActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        setContentView(R.layout.activity_alert_settings);
        bind(R.id.swSms, Prefs.SMS_ALERTS);
        bind(R.id.swSmsLocation, Prefs.SMS_LOCATION);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void bind(int id, String key) {
        MaterialSwitch sw = findViewById(id);
        sw.setSaveEnabled(false);
        sw.setChecked(Prefs.on(this, key));
        sw.setOnClickListener(v -> {
            Prefs.set(this, key, sw.isChecked());
            refresh();
        });
    }

    private void refresh() {
        boolean sms = Prefs.on(this, Prefs.SMS_ALERTS), chats = Chat.anyEnabled(this);
        findViewById(R.id.swSmsLocation).setEnabled(sms);
        findViewById(R.id.tvNoBot).setVisibility(chats ? View.GONE : View.VISIBLE);
        LinearLayout box = findViewById(R.id.alertRows);
        box.removeAllViews();
        for (AlertType t : AlertType.values()) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            TextView title = new TextView(this);
            title.setText(t.title);
            title.setTextSize(16);
            row.addView(title, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            if (t.canSms()) row.addView(check(R.string.ch_sms, t, t.smsKey(), t.smsChosen(this), sms));
            if (chats) row.addView(check(R.string.ch_bot, t, t.chatKey(), t.chat(this), true));
            row.setMinimumHeight(Math.round(48 * getResources().getDisplayMetrics().density));
            box.addView(row);
        }
    }

    private CheckBox check(int channel, AlertType t, String key, boolean checked, boolean enabled) {
        CheckBox b = new MaterialCheckBox(this);
        b.setText(channel);
        b.setContentDescription(getString(channel) + ": " + getString(t.title));
        b.setChecked(checked);
        b.setEnabled(enabled);
        b.setOnClickListener(v -> Prefs.set(this, key, b.isChecked()));
        return b;
    }
}
