package io.github.l1ve709.phoneguard;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.zxing.common.BitMatrix;

/** Sets up one-time codes for the commands sent to this phone. */
public class CodesActivity extends BaseActivity {
    private static final int QR = 480;

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE); // shows the key
        setContentView(R.layout.activity_codes);
        findViewById(R.id.btnCreateKey).setOnClickListener(v -> {
            try {
                Codes.delete(this);
                Codes.save(this, Codes.OWN, OneTimeCode.newKey());
                Prefs.set(this, Prefs.CODES_CHECKED, false);
            } catch (Exception e) {
                Log.w("PhoneGuard", "Cannot store the key", e);
                toast(R.string.codes_failed);
            }
            refresh();
        });
        findViewById(R.id.btnDeleteKey).setOnClickListener(v -> new MaterialAlertDialogBuilder(this)
                .setMessage(R.string.codes_delete_ask)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok, (d, w) -> { Codes.delete(this); refresh(); })
                .show());
        EditText code = findViewById(R.id.etCode);
        findViewById(R.id.btnCheckCode).setOnClickListener(v -> {
            boolean ok = Codes.accept(this, code.getText().toString().replace(" ", ""), System.currentTimeMillis());
            code.setText("");
            toast(ok ? R.string.codes_ok : R.string.codes_wrong);
            refresh();
        });
        MaterialSwitch only = findViewById(R.id.swCodesOnly);
        only.setSaveEnabled(false);
        only.setOnClickListener(v -> Prefs.set(this, Prefs.CODES_ONLY, only.isChecked()));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!isFinishing()) refresh();
    }

    private void refresh() {
        String key = Codes.has(this, Codes.OWN) ? Codes.key(this, Codes.OWN) : null;
        findViewById(R.id.noKey).setVisibility(key == null ? View.VISIBLE : View.GONE);
        findViewById(R.id.withKey).setVisibility(key == null ? View.GONE : View.VISIBLE);
        if (key == null) return;
        ((TextView) findViewById(R.id.tvKey)).setText(key.replaceAll("(.{4})(?=.)", "$1 "));
        ((ImageView) findViewById(R.id.qr)).setImageBitmap(picture(OneTimeCode.uri(key, Build.MODEL)));
        // Only after one code has worked, so that nobody locks themselves out
        MaterialSwitch only = findViewById(R.id.swCodesOnly);
        only.setEnabled(Prefs.on(this, Prefs.CODES_CHECKED));
        only.setChecked(Codes.required(this));
    }

    private static Bitmap picture(String text) {
        try {
            BitMatrix m = QrCode.encode(text, QR);
            int[] px = new int[QR * QR];
            for (int i = 0; i < px.length; i++) px[i] = m.get(i % QR, i / QR) ? Color.BLACK : Color.WHITE;
            return Bitmap.createBitmap(px, QR, QR, Bitmap.Config.RGB_565);
        } catch (Exception e) {
            Log.w("PhoneGuard", "No QR code", e);
            return null;
        }
    }
}
