package io.github.l1ve709.phoneguard;

import android.os.Build;
import android.os.Bundle;
import android.view.WindowManager;
import android.widget.EditText;

public class AlarmActivity extends BaseActivity {
    private final Runnable close = this::finishAndRemoveTask;

    @Override protected boolean needsPin() { return false; }

    @Override
    @SuppressWarnings("deprecation")
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        if (!Siren.isOn() && getIntent().getBooleanExtra(Notify.FROM_NOTIFICATION, false)) {
            // Android may still open a notification that was just cancelled, which would turn the screen
            // back on right after a lock command
            finishAndRemoveTask();
            return;
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        // Not in the manifest: there the system would turn the screen on before the check above
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        } else {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                    | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        }
        setContentView(R.layout.activity_alarm);
        EditText et = findViewById(R.id.etAlarmPin);
        findViewById(R.id.btnStopAlarm).setOnClickListener(v -> {
            boolean ok = accept(et.getText().toString());
            et.setText("");
            if (!ok) return;
            GuardService.run(this, GuardService.SIREN_STOP, null);
            finishAndRemoveTask();
        });
        Siren.onStopped = close;
        // In case the siren was already stopped while this screen was on its way
        et.postDelayed(() -> { if (!Siren.isOn()) finishAndRemoveTask(); }, 3000);
    }

    @Override
    protected void onDestroy() {
        if (Siren.onStopped == close) Siren.onStopped = null;
        super.onDestroy();
    }
}
