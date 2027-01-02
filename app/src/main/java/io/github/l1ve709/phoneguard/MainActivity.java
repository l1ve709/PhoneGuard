package io.github.l1ve709.phoneguard;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends BaseActivity {
    private static final int PICK_CONTACT = 1;
    private static final int MAX_NUMBERS = 3;
    /** Trusted numbers as shown; stored when Save is pressed, or at once after the first set-up. */
    private final List<String> numbers = new ArrayList<>();
    private int missing;

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        setContentView(R.layout.activity_main);

        numbers.addAll(Prefs.trusted(this));
        EditText number = findViewById(R.id.etTrusted);
        number.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence t, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence t, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable t) { preview(t.toString()); }
        });
        findViewById(R.id.btnAddNumber).setOnClickListener(v -> addNumber());
        findViewById(R.id.btnContact).setOnClickListener(v -> {
            try {
                startActivityForResult(new Intent(Intent.ACTION_PICK,
                        ContactsContract.CommonDataKinds.Phone.CONTENT_URI), PICK_CONTACT);
            } catch (ActivityNotFoundException e) {
                toast(R.string.err_no_contacts);
            }
        });
        findViewById(R.id.btnContinue).setOnClickListener(v -> startActivity(new Intent(this, SetupActivity.class)));
        findViewById(R.id.btnConnections).setOnClickListener(v -> ifReady(
                () -> startActivity(new Intent(this, ConnectionsActivity.class))));
        findViewById(R.id.btnAlerts).setOnClickListener(v -> ifReady(
                () -> startActivity(new Intent(this, AlertSettingsActivity.class))));
        findViewById(R.id.btnRemote).setOnClickListener(v -> startActivity(new Intent(this, RemoteActivity.class)));
        findViewById(R.id.btnCodes).setOnClickListener(v -> ifReady(
                () -> startActivity(new Intent(this, CodesActivity.class))));
        findViewById(R.id.btnSave).setOnClickListener(v -> save());

        toggle(R.id.swUnlock, Prefs.UNLOCK_WATCH);
        toggle(R.id.swTrusted, Prefs.TRUSTED_ONLY);
        toggle(R.id.swCharger, Prefs.ARM_CHARGER);
        toggle(R.id.swMotion, Prefs.ARM_MOTION);

        findViewById(R.id.btnEvents).setOnClickListener(v -> startActivity(new Intent(this, EventsActivity.class)));
        findViewById(R.id.btnTestSms).setOnClickListener(v -> ifReady(() -> {
            Alerts.test(this, getString(R.string.test_msg));
            toast(R.string.test_sent);
        }));
        findViewById(R.id.btnTestPhoto).setOnClickListener(v -> ifReady(() -> {
            GuardService.run(this, GuardService.PHOTO, null);
            toast(R.string.test_photo_started);
        }));
        findViewById(R.id.btnTestSiren).setOnClickListener(v -> ifReady(() -> {
            GuardService.run(this, GuardService.SIREN, null);
            startActivity(new Intent(this, AlarmActivity.class));
        }));

    }

    @Override
    protected void onResume() {
        super.onResume();
        if (isFinishing()) return;
        if (Prefs.hasPin(this)) GuardService.run(this, GuardService.REFRESH, null);
        refresh();
    }

    private void ifReady(Runnable r) {
        if (Prefs.hasPin(this)) r.run(); else toast(R.string.err_setup_first);
    }

    private void toggle(int id, String key) {
        MaterialSwitch sw = findViewById(id);
        sw.setSaveEnabled(false); // the stored setting is the only truth
        sw.setOnClickListener(v -> {
            if (!Prefs.hasPin(this)) {
                sw.setChecked(Prefs.on(this, key));
                toast(R.string.err_setup_first);
                return;
            }
            Prefs.set(this, key, sw.isChecked());
            GuardService.run(this, GuardService.REFRESH, null);
        });
    }

    // --- trusted numbers -----------------------------------------------------------------------

    private void preview(String raw) {
        TextView v = findViewById(R.id.tvNumber);
        String n = Numbers.normalize(this, raw);
        boolean show = Numbers.plausible(n);
        v.setVisibility(show ? View.VISIBLE : View.GONE);
        if (show) v.setText(n.startsWith("+") ? Numbers.pretty(n) : getString(R.string.number_unknown));
    }

    /** Takes over the number from the input field. Returns false if there is something wrong with it. */
    private boolean addNumber() {
        EditText et = findViewById(R.id.etTrusted);
        String raw = et.getText().toString().trim();
        if (raw.isEmpty()) return true;
        String n = Numbers.normalize(this, raw);
        if (!Numbers.plausible(n)) { toast(R.string.err_trusted_missing); return false; }
        if (!numbers.contains(n)) {
            if (numbers.size() >= MAX_NUMBERS) { toast(R.string.err_trusted_missing); return false; }
            numbers.add(n);
        }
        et.setText("");
        storeNumbers();
        return true;
    }

    private void storeNumbers() {
        if (Prefs.hasPin(this) && !numbers.isEmpty()) Prefs.setTrusted(this, numbers);
        refresh();
    }

    private void showNumbers() {
        LinearLayout box = findViewById(R.id.numbers);
        box.removeAllViews();
        for (String n : numbers) {
            TextView v = row(Numbers.pretty(n) + "   ✕");
            v.setContentDescription(getString(R.string.number_remove, n));
            v.setOnClickListener(x -> new MaterialAlertDialogBuilder(this)
                    .setMessage(getString(R.string.number_remove, n))
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton(android.R.string.ok, (d, w) -> {
                        if (numbers.size() == 1 && Prefs.hasPin(this)) { toast(R.string.number_last); return; }
                        numbers.remove(n);
                        storeNumbers();
                    }).show());
            box.addView(v);
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != PICK_CONTACT || res != RESULT_OK || data == null || data.getData() == null) return;
        try (Cursor c = getContentResolver().query(data.getData(),
                new String[]{ContactsContract.CommonDataKinds.Phone.NUMBER}, null, null, null)) {
            if (c != null && c.moveToFirst()) ((EditText) findViewById(R.id.etTrusted)).setText(c.getString(0));
        }
    }

    private void save() {
        EditText e1 = findViewById(R.id.etPin), e2 = findViewById(R.id.etPin2);
        String p1 = e1.getText().toString();
        boolean first = !Prefs.hasPin(this);

        if (first || !p1.isEmpty()) {
            if (p1.length() < PinHasher.MIN_LENGTH || p1.length() > PinHasher.MAX_LENGTH) {
                toast(R.string.err_pin_short);
                return;
            }
            if (PinHasher.isWeak(p1)) { toast(R.string.err_pin_weak); return; }
        }
        if (!p1.equals(e2.getText().toString())) { toast(R.string.err_pin_mismatch); return; }
        if (!addNumber()) return;
        if (numbers.isEmpty()) { toast(R.string.err_trusted_missing); return; }

        if (!p1.isEmpty()) Prefs.setPin(this, p1);
        Session.unlock();
        Prefs.setTrusted(this, numbers);
        SimMonitor.trustCurrent(this);
        e1.setText("");
        e2.setText("");
        toast(R.string.msg_saved);
        GuardService.run(this, GuardService.REFRESH, null);
        refresh();
        if (first && SetupStep.missing(this) > 0) startActivity(new Intent(this, SetupActivity.class));
    }

    // --- status and set-up steps ---------------------------------------------------------------

    private void refresh() {
        ((MaterialSwitch) findViewById(R.id.swUnlock)).setChecked(Prefs.on(this, Prefs.UNLOCK_WATCH));
        ((MaterialSwitch) findViewById(R.id.swTrusted)).setChecked(Prefs.on(this, Prefs.TRUSTED_ONLY));
        ((MaterialSwitch) findViewById(R.id.swCharger)).setChecked(Prefs.on(this, Prefs.ARM_CHARGER));
        ((MaterialSwitch) findViewById(R.id.swMotion)).setChecked(Prefs.on(this, Prefs.ARM_MOTION));
        StringBuilder chats = new StringBuilder();
        for (Chat chat : Chat.ALL) {
            String state = !chat.enabled(this) ? "—" : chat.error(this).isEmpty() ? "✅" : "⚠️";
            chats.append(chats.length() == 0 ? "" : "    ").append(chat.name).append(" ").append(state);
        }
        ((TextView) findViewById(R.id.tvChats)).setText(chats);
        showNumbers();

        ((LinearLayout) findViewById(R.id.checks)).removeAllViews();
        missing = 0;
        check(R.string.chk_setup, Prefs.hasPin(this) && !Prefs.trusted(this).isEmpty(),
                () -> findViewById(R.id.etPin).requestFocus());
        for (SetupStep step : SetupStep.all()) {
            check(step.title, step.done(this), () -> startActivity(
                    new Intent(this, SetupActivity.class).putExtra(SetupActivity.STEP, step.name())));
        }
        ((TextView) findViewById(R.id.tvState)).setText(
                missing == 0 ? getString(R.string.state_ok) : getString(R.string.state_todo, missing));
        findViewById(R.id.btnContinue).setVisibility(
                Prefs.hasPin(this) && SetupStep.missing(this) > 0 ? View.VISIBLE : View.GONE);
        findViewById(R.id.tvSamsung).setVisibility(SetupActivity.isSamsung() ? View.VISIBLE : View.GONE);
    }

    private TextView row(String text) {
        TextView v = new TextView(this);
        v.setText(text);
        v.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        int pad = Math.round(12 * getResources().getDisplayMetrics().density);
        v.setPadding(0, pad, 0, pad);
        return v;
    }

    private void check(int label, boolean ok, Runnable fix) {
        TextView v = row((ok ? "✅  " : "❌  ") + getString(label));
        if (!ok) {
            missing++;
            v.setOnClickListener(x -> fix.run());
        }
        ((LinearLayout) findViewById(R.id.checks)).addView(v);
    }
}
