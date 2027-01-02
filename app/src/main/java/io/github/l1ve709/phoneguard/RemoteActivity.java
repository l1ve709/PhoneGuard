package io.github.l1ve709.phoneguard;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * Buttons for the commands to another phone that runs PhoneGuard. The finished message opens in the user's own
 * messaging app, so this works without any permission and without setting up protection here.
 */
public class RemoteActivity extends BaseActivity {
    private static final int SCAN = 1, CONTACT = 2;
    private static final String NUMBER = "remote_number", LAST = "remote_last";

    private boolean editing;

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        setContentView(R.layout.activity_remote);
        editing = Prefs.getString(this, NUMBER).isEmpty() || s != null && s.getBoolean("editing");
        EditText number = field(R.id.etRemoteNumber);
        number.setText(Prefs.getString(this, NUMBER));
        field(R.id.etRemoteKey).setSaveEnabled(false);
        field(R.id.etRemotePin).setSaveEnabled(false);

        findViewById(R.id.btnRemoteContact).setOnClickListener(v -> open(new Intent(Intent.ACTION_PICK,
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI), CONTACT, R.string.err_no_contacts));
        findViewById(R.id.btnScan).setOnClickListener(v -> startActivityForResult(
                new Intent(this, ScanActivity.class), SCAN));
        findViewById(R.id.btnRemoteSave).setOnClickListener(v -> save());
        findViewById(R.id.btnRemoteEdit).setOnClickListener(v -> { editing = true; refresh(); });
        findViewById(R.id.btnRemoteForget).setOnClickListener(v -> {
            Prefs.setString(this, Codes.REMOTE, "");
            toast(R.string.remote_forgotten);
            refresh();
        });

        command(R.id.cmdLocate, "locate");
        command(R.id.cmdTrack, "track 15");
        command(R.id.cmdUntrack, "untrack");
        command(R.id.cmdAlarm, "alarm");
        command(R.id.cmdStop, "stop");
        command(R.id.cmdPhoto, "photo");
        command(R.id.cmdLock, "lock");
        command(R.id.cmdRing, "ring");
        command(R.id.cmdInfo, "info");
        findViewById(R.id.cmdWipe).setOnClickListener(v -> new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.cmd_wipe)
                .setMessage(R.string.remote_wipe_ask)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.cmd_wipe, (d, w) -> send("wipe"))
                .show());
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putBoolean("editing", editing);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!isFinishing()) refresh();
    }

    private EditText field(int id) { return findViewById(id); }
    private void command(int id, String text) { findViewById(id).setOnClickListener(v -> send(text)); }

    private void refresh() {
        boolean key = Codes.has(this, Codes.REMOTE);
        findViewById(R.id.remoteEdit).setVisibility(editing ? View.VISIBLE : View.GONE);
        findViewById(R.id.remoteReady).setVisibility(editing ? View.GONE : View.VISIBLE);
        findViewById(R.id.btnRemoteForget).setVisibility(key ? View.VISIBLE : View.GONE);
        findViewById(R.id.etRemotePin).setVisibility(key ? View.GONE : View.VISIBLE);
        ((TextView) findViewById(R.id.tvRemote)).setText(Numbers.pretty(Prefs.getString(this, NUMBER)) + "\n"
                + getString(key ? R.string.remote_with_key : R.string.remote_with_pin));
    }

    private void save() {
        String n = Numbers.normalize(this, field(R.id.etRemoteNumber).getText().toString());
        if (!Numbers.plausible(n)) { toast(R.string.remote_bad_number); return; }
        String typed = field(R.id.etRemoteKey).getText().toString();
        if (!typed.trim().isEmpty() && !saveKey(OneTimeCode.parseKey(typed))) return;
        Prefs.setString(this, NUMBER, n);
        field(R.id.etRemoteNumber).setText(n);
        field(R.id.etRemoteKey).setText("");
        editing = false;
        refresh();
    }

    private boolean saveKey(String key) {
        if (key == null) { toast(R.string.remote_bad_key); return false; }
        try {
            Codes.save(this, Codes.REMOTE, key);
            Prefs.setLong(this, LAST, 0);
            return true;
        } catch (Exception e) {
            Log.w("PhoneGuard", "Cannot store the key", e);
            toast(R.string.codes_failed);
            return false;
        }
    }

    private void send(String command) {
        String secret;
        if (Codes.has(this, Codes.REMOTE)) {
            String key = Codes.key(this, Codes.REMOTE);
            if (key == null) { toast(R.string.codes_failed); return; }
            long step = OneTimeCode.next(System.currentTimeMillis(), Prefs.getLong(this, LAST));
            if (step < 0) { toast(R.string.remote_wait); return; }
            Prefs.setLong(this, LAST, step);
            secret = OneTimeCode.at(key, step);
        } else {
            secret = field(R.id.etRemotePin).getText().toString();
            if (secret.length() < PinHasher.MIN_LENGTH) { toast(R.string.remote_pin_missing); return; }
        }
        open(new Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", Prefs.getString(this, NUMBER), null))
                .putExtra("sms_body", secret + " " + command), 0, R.string.remote_no_sms_app);
    }

    private void open(Intent i, int request, int error) {
        try {
            if (request == 0) startActivity(i); else startActivityForResult(i, request);
        } catch (ActivityNotFoundException e) {
            toast(error);
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK || data == null) return;
        if (req == SCAN) {
            if (saveKey(data.getStringExtra(ScanActivity.KEY))) toast(R.string.remote_key_saved);
        } else if (data.getData() != null) {
            try (Cursor c = getContentResolver().query(data.getData(),
                    new String[]{ContactsContract.CommonDataKinds.Phone.NUMBER}, null, null, null)) {
                if (c != null && c.moveToFirst()) field(R.id.etRemoteNumber).setText(c.getString(0));
            }
        }
    }
}
