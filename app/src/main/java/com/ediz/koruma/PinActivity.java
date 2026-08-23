package com.ediz.koruma;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class PinActivity extends Activity {

    private static final int WRONG_LIMIT = 3;

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        setContentView(R.layout.activity_pin);

        EditText et = findViewById(R.id.etPinEntry);
        Button btn = findViewById(R.id.btnUnlock);
        btn.setOnClickListener(v -> {
            String entry = et.getText().toString();
            if (entry.equals(Prefs.pin(this))) {
                Prefs.setSessionUnlocked(this, true);
                Prefs.setWrongPinCount(this, 0);
                startActivity(new Intent(this, MainActivity.class));
                finish();
            } else {
                int wrong = Prefs.wrongPinCount(this) + 1;
                Prefs.setWrongPinCount(this, wrong);
                Toast.makeText(this, getString(R.string.wrong_pin_fmt, wrong, WRONG_LIMIT), Toast.LENGTH_SHORT).show();
                if (wrong >= WRONG_LIMIT) {
                    Prefs.setWrongPinCount(this, 0);
                    intruderAlert();
                }
            }
        });
    }

    private void intruderAlert() {
        String trusted = Prefs.trusted(this);
        if (!trusted.isEmpty()) {
            SmsSender.send(this, trusted, getString(R.string.sms_intruder_app));
        }
        try { startForegroundService(new Intent(this, PhotoService.class)); } catch (Throwable ignored) { }
    }

    @Override
    public void onBackPressed() { finishAffinity(); }

    @Override
    protected void onResume() {
        super.onResume();
        if (Prefs.sessionUnlocked(this)) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
        }
    }
}
