package com.ediz.koruma;

import android.Manifest;
import android.app.Activity;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {

    private static final int REQ_PERMS = 1;
    private static final int REQ_ADMIN = 2;
    private static final int REQ_BG_LOC = 3;

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        // On first launch there is no PIN to ask for yet
        if (!Prefs.pin(this).isEmpty() && !Prefs.sessionUnlocked(this)) {
            startActivity(new Intent(this, PinActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_main);

        findViewById(R.id.btnSave).setOnClickListener(v -> save());
        findViewById(R.id.btnAdmin).setOnClickListener(v -> requestAdmin());
        findViewById(R.id.btnPerms).setOnClickListener(v -> requestPerms());
        findViewById(R.id.btnBattery).setOnClickListener(v -> battery());
        android.widget.CheckBox cb = findViewById(R.id.cbRebootAlert);
        cb.setChecked(Prefs.rebootAlert(this));
        cb.setOnCheckedChangeListener((b, checked) -> Prefs.setRebootAlert(this, checked));
    }

    private void save() {
        String p1 = ((EditText) findViewById(R.id.etPin)).getText().toString();
        String p2 = ((EditText) findViewById(R.id.etPin2)).getText().toString();
        String t = ((EditText) findViewById(R.id.etTrusted)).getText().toString().trim();

        if (p1.length() < 6) { toast(getString(R.string.err_pin_short)); return; }
        if (!p1.equals(p2)) { toast(getString(R.string.err_pin_mismatch)); return; }
        if (t.isEmpty()) { toast(getString(R.string.err_trusted_missing)); return; }

        Prefs.setPin(this, p1);
        Prefs.setSessionUnlocked(this, true);
        Prefs.setTrusted(this, t);
        SimChangeReceiver.refreshSignature(this);
        toast(getString(R.string.msg_saved));
        updateStatus();
    }

    private void requestAdmin() {
        ComponentName admin = new ComponentName(this, AdminReceiver.class);
        DevicePolicyManager dpm = (DevicePolicyManager) getSystemService(Context.DEVICE_POLICY_SERVICE);
        if (dpm != null && dpm.isAdminActive(admin)) {
            toast(getString(R.string.msg_admin_active));
            return;
        }
        Intent i = new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin)
                .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                        getString(R.string.admin_explanation));
        startActivityForResult(i, REQ_ADMIN);
    }

    private void requestPerms() {
        List<String> need = new ArrayList<>();
        add(need, Manifest.permission.RECEIVE_SMS);
        add(need, Manifest.permission.SEND_SMS);
        add(need, Manifest.permission.ACCESS_FINE_LOCATION);
        add(need, Manifest.permission.READ_PHONE_STATE);
        add(need, Manifest.permission.CAMERA);
        if (Build.VERSION.SDK_INT >= 33) add(need, Manifest.permission.POST_NOTIFICATIONS);
        if (!need.isEmpty()) requestPermissions(need.toArray(new String[0]), REQ_PERMS);

        try {
            requestPermissions(new String[]{Manifest.permission.READ_PHONE_NUMBERS}, 5);
        } catch (Throwable ignored) { }
    }

    private void add(List<String> l, String p) {
        if (checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) l.add(p);
    }

    private void battery() {
        try {
            PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
            if (pm.isIgnoringBatteryOptimizations(getPackageName())) {
                toast(getString(R.string.msg_battery_already));
                return;
            }
            startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:" + getPackageName())));
        } catch (Throwable e) {
            toast(getString(R.string.msg_battery_manual));
        }
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        super.onRequestPermissionsResult(code, perms, results);
        if (code == REQ_PERMS) {
            boolean allGranted = true;
            for (int r : results) if (r != PackageManager.PERMISSION_GRANTED) allGranted = false;

            if (allGranted && Build.VERSION.SDK_INT >= 29
                    && checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.ACCESS_BACKGROUND_LOCATION}, REQ_BG_LOC);
                return;
            }
            toast(getString(allGranted ? R.string.msg_perms_ok : R.string.msg_perms_denied));
            updateStatus();
        } else if (code == REQ_BG_LOC) {
            updateStatus();
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_ADMIN) updateStatus();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateStatus();
    }

    private void updateStatus() {
        DevicePolicyManager dpm = (DevicePolicyManager) getSystemService(Context.DEVICE_POLICY_SERVICE);
        boolean admin = dpm != null && dpm.isAdminActive(new ComponentName(this, AdminReceiver.class));
        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        boolean batt = pm.isIgnoringBatteryOptimizations(getPackageName());

        String ok = getString(R.string.val_ok);
        String no = getString(R.string.val_missing);

        boolean smsOk = checkSelfPermission(Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED
                && checkSelfPermission(Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED;
        boolean bgLoc = checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED;

        StringBuilder sb = new StringBuilder(getString(R.string.status_title)).append("\n");
        sb.append(getString(R.string.status_pin, Prefs.pin(this).isEmpty()
                ? getString(R.string.val_notset) : ok)).append("\n");
        sb.append(getString(R.string.status_trusted, Prefs.trusted(this).isEmpty()
                ? no : "✔ " + Prefs.trusted(this))).append("\n");
        sb.append(getString(R.string.status_admin, admin
                ? getString(R.string.val_active) : getString(R.string.val_disabled))).append("\n");
        sb.append(getString(R.string.status_sms, smsOk ? ok : no)).append("\n");
        sb.append(getString(R.string.status_location, LocationHelper.hasPermission(this) ? ok : no)).append("\n");
        sb.append(getString(R.string.status_bgloc, bgLoc ? ok : getString(R.string.val_off_bg))).append("\n");
        sb.append(getString(R.string.status_battery, batt
                ? getString(R.string.val_exempt) : getString(R.string.val_disabled))).append("\n");
        sb.append(getString(R.string.status_simsig, Prefs.simSig(this).isEmpty()
                ? getString(R.string.val_pending) : ok)).append("\n");
        sb.append("• ").append(getString(Prefs.rebootAlert(this)
                ? R.string.val_ok : R.string.val_disabled)).append(" ")
                .append(getString(R.string.lbl_reboot_alert));

        TextView tv = findViewById(R.id.tvStatus);
        tv.setText(sb.toString());
    }

    private void toast(String m) { Toast.makeText(this, m, Toast.LENGTH_SHORT).show(); }
}
