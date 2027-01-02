package io.github.l1ve709.phoneguard;

import android.content.Intent;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

/** Tracks visibility and sends the user to the PIN screen when the app is locked. */
abstract class BaseActivity extends AppCompatActivity {

    protected boolean needsPin() { return true; }

    @Override
    protected void onStart() {
        super.onStart();
        Session.started();
        Prefs.migrate(this);
        if (needsPin() && Prefs.hasPin(this) && !Session.isUnlocked()) {
            startActivity(new Intent(this, PinActivity.class));
            finish();
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        Session.stopped();
    }

    protected void toast(int res) { Toast.makeText(this, res, Toast.LENGTH_LONG).show(); }

    /** Shows why a PIN was not accepted; returns true if it was correct. */
    protected boolean accept(String pin) {
        switch (Session.tryPin(this, pin)) {
            case OK: return true;
            case WAIT:
                Toast.makeText(this, getString(R.string.pin_wait, Session.waitMinutes(this)), Toast.LENGTH_LONG).show();
                return false;
            default: toast(R.string.wrong_pin); return false;
        }
    }
}
