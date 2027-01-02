package io.github.l1ve709.phoneguard;

import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;

public class PinActivity extends BaseActivity {

    @Override protected boolean needsPin() { return false; }

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        setContentView(R.layout.activity_pin);
        EditText et = findViewById(R.id.etPinEntry);
        findViewById(R.id.btnUnlock).setOnClickListener(v -> {
            boolean ok = accept(et.getText().toString());
            et.setText("");
            if (!ok) return;
            Session.unlock();
            startActivity(new Intent(this, MainActivity.class));
            finish();
        });
    }
}
