package io.github.l1ve709.phoneguard;

import android.annotation.SuppressLint;
import android.app.admin.DevicePolicyManager;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.List;

/** Asks for one permission at a time and explains it first. Moves on by itself once it is granted. */
public class SetupActivity extends BaseActivity {
    static final String STEP = "step";
    private static final int REQUEST = 1;

    private final List<SetupStep> steps = SetupStep.all();
    private int index = -1;
    /** Set once the current step was refused, so the way through the system settings is shown. */
    private boolean refused;

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        setContentView(R.layout.activity_setup);
        if (s != null) {
            index = s.getInt("index");
            refused = s.getBoolean("refused");
        } else if (getIntent().hasExtra(STEP)) {
            index = steps.indexOf(SetupStep.valueOf(getIntent().getStringExtra(STEP)));
        }
        findViewById(R.id.btnStep).setOnClickListener(v -> request(steps.get(index)));
        findViewById(R.id.btnSkip).setOnClickListener(v -> next());
        findViewById(R.id.btnAppInfo).setOnClickListener(v -> startActivity(new Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))));
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("index", index);
        out.putBoolean("refused", refused);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (isFinishing()) return;
        if (index < 0 || steps.get(index).done(this)) next(); else show();
    }

    /** Goes to the next step that is still open; skipped ones are not asked again this time. */
    private void next() {
        refused = false;
        do index++; while (index < steps.size() && steps.get(index).done(this));
        if (index < steps.size()) { show(); return; }
        index = steps.size() - 1;
        finish();
    }

    private void show() {
        SetupStep s = steps.get(index);
        ((TextView) findViewById(R.id.tvStepNo)).setText(getString(R.string.st_progress, index + 1, steps.size()));
        LinearProgressIndicator bar = findViewById(R.id.progress);
        bar.setMax(steps.size());
        bar.setProgressCompat(index + 1, true);
        ((TextView) findViewById(R.id.tvStepTitle)).setText(s.title);
        ((TextView) findViewById(R.id.tvStepWhy)).setText(s.why);
        ((Button) findViewById(R.id.btnStep)).setText(R.string.st_allow);
        int help = refused ? View.VISIBLE : View.GONE;
        findViewById(R.id.tvRefused).setVisibility(help);
        findViewById(R.id.btnAppInfo).setVisibility(help);
    }

    @SuppressLint("BatteryLife")
    private void request(SetupStep s) {
        try {
            if (s == SetupStep.ADMIN) {
                refused = true; // only visible if the user comes back without having allowed it
                startActivity(new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                        .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, new ComponentName(this, AdminReceiver.class))
                        .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, getString(R.string.st_admin_why)));
            } else if (s == SetupStep.BATTERY) {
                startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                        Uri.parse("package:" + getPackageName())));
            } else if (s == SetupStep.BACKGROUND && !SetupStep.LOCATION.done(this)) {
                // Android ignores this request without the normal location permission
                index = steps.indexOf(SetupStep.LOCATION);
                show();
            } else {
                requestPermissions(s.permissions, REQUEST);
            }
        } catch (ActivityNotFoundException e) {
            refused = true;
            show();
        }
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        // onResume follows and either moves on or shows the help
        refused = results.length > 0 && !steps.get(index).done(this);
    }

    static boolean isSamsung() { return "samsung".equalsIgnoreCase(Build.MANUFACTURER); }
}
