package com.ediz.koruma;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.admin.DevicePolicyManager;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.util.Log;
import android.util.TypedValue;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.materialswitch.MaterialSwitch;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends BaseActivity {
    private static final int REQ_PERMS = 1;
    private static final int REQ_BG_LOC = 2;
    private int missing;

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        setContentView(R.layout.activity_main);

        ((EditText) findViewById(R.id.etTrusted)).setText(String.join(", ", Prefs.trusted(this)));
        ((EditText) findViewById(R.id.etChat)).setText(Telegram.chat(this));
        findViewById(R.id.btnSave).setOnClickListener(v -> save());

        toggle(R.id.swReboot, Prefs.REBOOT_ALERT);
        toggle(R.id.swLow, Prefs.LOW_BATTERY);
        toggle(R.id.swUnlock, Prefs.UNLOCK_WATCH);
        toggle(R.id.swTrusted, Prefs.TRUSTED_ONLY);
        toggle(R.id.swCharger, Prefs.ARM_CHARGER);
        toggle(R.id.swMotion, Prefs.ARM_MOTION);

        findViewById(R.id.btnEvents).setOnClickListener(v -> startActivity(new Intent(this, EventsActivity.class)));
        findViewById(R.id.btnTestSms).setOnClickListener(v -> ifReady(() -> {
            Alerts.raise(this, getString(R.string.test_msg));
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

        findViewById(R.id.btnTgSave).setOnClickListener(v -> saveTelegram());
        findViewById(R.id.btnTgOff).setOnClickListener(v -> {
            Telegram.disable(this);
            ((EditText) findViewById(R.id.etChat)).setText("");
            refresh();
        });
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

    private void save() {
        EditText e1 = findViewById(R.id.etPin), e2 = findViewById(R.id.etPin2), et = findViewById(R.id.etTrusted);
        String p1 = e1.getText().toString();
        List<String> numbers = Prefs.splitNumbers(et.getText().toString());
        boolean keepPin = p1.isEmpty() && Prefs.hasPin(this);

        if (!keepPin && (p1.length() < PinHasher.MIN_LENGTH || p1.length() > PinHasher.MAX_LENGTH)) {
            toast(R.string.err_pin_short);
            return;
        }
        if (!p1.equals(e2.getText().toString())) { toast(R.string.err_pin_mismatch); return; }
        if (numbers.isEmpty() || numbers.size() > 3) { toast(R.string.err_trusted_missing); return; }
        for (String n : numbers) if (!n.matches("\\+?\\d{5,15}")) { toast(R.string.err_trusted_missing); return; }

        if (!keepPin) Prefs.setPin(this, p1);
        Session.unlock();
        Prefs.setTrusted(this, numbers);
        SimMonitor.trustCurrent(this);
        e1.setText("");
        e2.setText("");
        toast(R.string.msg_saved);
        GuardService.run(this, GuardService.REFRESH, null);
        refresh();
    }

    private void saveTelegram() {
        String token = ((EditText) findViewById(R.id.etToken)).getText().toString().trim();
        String chat = ((EditText) findViewById(R.id.etChat)).getText().toString().trim();
        if (!Telegram.validToken(token) || !Telegram.validChat(chat)) { toast(R.string.tg_bad); return; }
        Context app = getApplicationContext();
        Telegram.IO.execute(() -> {
            boolean ok = false;
            try {
                Telegram.configure(app, token, chat);
                Telegram.send(app, getString(R.string.test_msg), null);
                ok = true;
            } catch (Exception e) {
                Log.w("PhoneGuard", "Telegram test failed: " + e.getClass().getSimpleName());
                Telegram.disable(app);
            }
            boolean success = ok;
            runOnUiThread(() -> {
                toast(success ? R.string.tg_ok : R.string.tg_fail);
                if (success) ((EditText) findViewById(R.id.etToken)).setText("");
                refresh();
            });
        });
    }

    // --- status and set-up steps ---------------------------------------------------------------

    private boolean granted(String p) { return checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED; }

    private List<String> missingPermissions() {
        List<String> all = new ArrayList<>();
        all.add(Manifest.permission.RECEIVE_SMS);
        all.add(Manifest.permission.SEND_SMS);
        all.add(Manifest.permission.ACCESS_FINE_LOCATION);
        all.add(Manifest.permission.ACCESS_COARSE_LOCATION);
        all.add(Manifest.permission.READ_PHONE_STATE);
        all.add(Manifest.permission.CAMERA);
        if (Build.VERSION.SDK_INT >= 33) all.add(Manifest.permission.POST_NOTIFICATIONS);
        all.removeIf(this::granted);
        return all;
    }

    private boolean batteryExempt() {
        return getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName());
    }

    private void refresh() {
        ((MaterialSwitch) findViewById(R.id.swReboot)).setChecked(Prefs.on(this, Prefs.REBOOT_ALERT));
        ((MaterialSwitch) findViewById(R.id.swLow)).setChecked(Prefs.on(this, Prefs.LOW_BATTERY));
        ((MaterialSwitch) findViewById(R.id.swUnlock)).setChecked(Prefs.on(this, Prefs.UNLOCK_WATCH));
        ((MaterialSwitch) findViewById(R.id.swTrusted)).setChecked(Prefs.on(this, Prefs.TRUSTED_ONLY));
        ((MaterialSwitch) findViewById(R.id.swCharger)).setChecked(Prefs.on(this, Prefs.ARM_CHARGER));
        ((MaterialSwitch) findViewById(R.id.swMotion)).setChecked(Prefs.on(this, Prefs.ARM_MOTION));
        ((TextView) findViewById(R.id.tvTelegram)).setText(Telegram.enabled(this) ? R.string.tg_on : R.string.tg_hint);

        ((LinearLayout) findViewById(R.id.checks)).removeAllViews();
        missing = 0;
        check(R.string.chk_setup, Prefs.hasPin(this) && !Prefs.trusted(this).isEmpty(),
                () -> findViewById(R.id.etPin).requestFocus());
        check(R.string.chk_perms, missingPermissions().isEmpty(), this::requestPerms);
        if (Build.VERSION.SDK_INT >= 29) {
            check(R.string.chk_bg, granted(Manifest.permission.ACCESS_BACKGROUND_LOCATION), this::requestBackground);
        }
        check(R.string.chk_admin, AdminReceiver.isActive(this), this::requestAdmin);
        check(R.string.chk_battery, batteryExempt(), this::requestBattery);
        TextView state = findViewById(R.id.tvState);
        state.setText(missing == 0 ? getString(R.string.state_ok) : getString(R.string.state_todo, missing));
    }

    private void check(int label, boolean ok, Runnable fix) {
        TextView v = new TextView(this);
        v.setText((ok ? "✅  " : "❌  ") + getString(label));
        v.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        int pad = Math.round(12 * getResources().getDisplayMetrics().density);
        v.setPadding(0, pad, 0, pad);
        if (!ok) {
            missing++;
            v.setOnClickListener(x -> fix.run());
        }
        ((LinearLayout) findViewById(R.id.checks)).addView(v);
    }

    private void requestPerms() { requestPermissions(missingPermissions().toArray(new String[0]), REQ_PERMS); }

    private void requestBackground() {
        // Android only accepts this request after the normal location permission, and on its own
        if (!granted(Manifest.permission.ACCESS_FINE_LOCATION)) { requestPerms(); return; }
        if (Build.VERSION.SDK_INT >= 29) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_BACKGROUND_LOCATION}, REQ_BG_LOC);
        }
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        super.onRequestPermissionsResult(code, perms, results);
        for (int r : results) {
            if (r != PackageManager.PERMISSION_GRANTED) { toast(R.string.msg_perms_denied); break; }
        }
        refresh();
    }

    private void requestAdmin() {
        startActivity(new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, new ComponentName(this, AdminReceiver.class))
                .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, getString(R.string.admin_explanation)));
    }

    @SuppressLint("BatteryLife")
    private void requestBattery() {
        try {
            startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:" + getPackageName())));
        } catch (ActivityNotFoundException e) {
            toast(R.string.msg_battery_manual);
        }
    }
}
