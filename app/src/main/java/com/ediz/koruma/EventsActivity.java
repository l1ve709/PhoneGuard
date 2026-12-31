package com.ediz.koruma;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.WindowManager;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.ListView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class EventsActivity extends BaseActivity {
    private static final int EXPORT = 1;
    private List<EventLog.Event> events = new ArrayList<>();

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        // Keep positions and photos out of screenshots and the recent apps list
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        setContentView(R.layout.activity_events);
        ((ListView) findViewById(R.id.list)).setOnItemClickListener((p, v, pos, id) -> open(events.get(pos)));
        findViewById(R.id.btnExport).setOnClickListener(v -> startActivityForResult(
                new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                        .setType("text/csv").putExtra(Intent.EXTRA_TITLE, "phoneguard-events.csv"), EXPORT));
        findViewById(R.id.btnClear).setOnClickListener(v -> new MaterialAlertDialogBuilder(this)
                .setMessage(R.string.ev_clear_confirm)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.ev_clear, (d, w) -> Telegram.IO.execute(() -> {
                    EventLog.clear(getApplicationContext());
                    runOnUiThread(this::load);
                })).show());
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        Telegram.IO.execute(() -> {
            List<EventLog.Event> l = EventLog.all(getApplicationContext());
            runOnUiThread(() -> show(l));
        });
    }

    private void show(List<EventLog.Event> l) {
        events = l;
        List<String> rows = new ArrayList<>();
        for (EventLog.Event e : l) rows.add(DateFormat.getDateTimeInstance().format(new Date(e.id)) + "\n" + e.text);
        ((ListView) findViewById(R.id.list)).setAdapter(
                new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, rows));
        findViewById(R.id.tvEmpty).setVisibility(l.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void open(EventLog.Event e) {
        MaterialAlertDialogBuilder d = new MaterialAlertDialogBuilder(this)
                .setMessage(e.text).setPositiveButton(android.R.string.ok, null);
        if (!e.photo) { d.show(); return; }
        Telegram.IO.execute(() -> {
            byte[] jpeg = EventLog.photo(getApplicationContext(), e.id);
            Bitmap b = jpeg == null ? null : BitmapFactory.decodeByteArray(jpeg, 0, jpeg.length);
            runOnUiThread(() -> {
                if (isFinishing()) return;
                ImageView v = new ImageView(this);
                v.setAdjustViewBounds(true);
                v.setImageBitmap(b);
                d.setView(v).show();
            });
        });
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != EXPORT || res != RESULT_OK || data == null || data.getData() == null) return;
        Uri to = data.getData();
        Telegram.IO.execute(() -> {
            boolean ok = false;
            try (OutputStream o = getContentResolver().openOutputStream(to)) {
                StringBuilder csv = new StringBuilder("time,event\r\n");
                SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);
                for (EventLog.Event e : EventLog.all(getApplicationContext())) {
                    csv.append(f.format(new Date(e.id))).append(",\"").append(e.text.replace("\"", "\"\"")).append("\"\r\n");
                }
                o.write(csv.toString().getBytes(StandardCharsets.UTF_8));
                ok = true;
            } catch (Exception e) {
                Log.w("PhoneGuard", "Export failed", e);
            }
            int msg = ok ? R.string.ev_exported : R.string.ev_export_failed;
            runOnUiThread(() -> toast(msg));
        });
    }
}
