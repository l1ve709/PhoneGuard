package io.github.l1ve709.phoneguard;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.hardware.Camera;
import android.os.Bundle;
import android.util.Log;
import android.view.Surface;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Scans the key of the other phone. Uses the old camera API because it needs the least code for a preview. */
@SuppressWarnings("deprecation")
public class ScanActivity extends BaseActivity implements SurfaceHolder.Callback {
    static final String KEY = "key";

    private final ExecutorService decoder = Executors.newSingleThreadExecutor();
    private Camera camera;
    private boolean asked;

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        asked = s != null;
        setContentView(R.layout.activity_scan);
        ((SurfaceView) findViewById(R.id.preview)).getHolder().addCallback(this);
        findViewById(R.id.btnCancel).setOnClickListener(v -> finish());
    }

    @Override public void surfaceCreated(SurfaceHolder h) { start(); }
    @Override public void surfaceChanged(SurfaceHolder h, int format, int w, int height) { }
    @Override public void surfaceDestroyed(SurfaceHolder h) { stop(); }

    private void start() {
        if (camera != null) return;
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            if (!asked) requestPermissions(new String[]{Manifest.permission.CAMERA}, 1);
            asked = true;
            return;
        }
        try {
            camera = Camera.open(0);
            Camera.Parameters p = camera.getParameters();
            Camera.Size best = p.getPreviewSize();
            for (Camera.Size z : p.getSupportedPreviewSizes()) {
                if (z.width <= 1280 && z.width >= 640 && (best.width > 1280 || z.width > best.width)) best = z;
            }
            p.setPreviewSize(best.width, best.height);
            if (p.getSupportedFocusModes().contains(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE)) {
                p.setFocusMode(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE);
            }
            camera.setParameters(p);
            camera.setDisplayOrientation(rotation());
            camera.setPreviewDisplay(((SurfaceView) findViewById(R.id.preview)).getHolder());
            camera.startPreview();
            camera.setOneShotPreviewCallback(this::frame);
        } catch (Exception e) {
            Log.w("PhoneGuard", "Cannot scan", e);
            toast(R.string.scan_failed);
            finish();
        }
    }

    private int rotation() {
        Camera.CameraInfo info = new Camera.CameraInfo();
        Camera.getCameraInfo(0, info);
        int screen = getWindowManager().getDefaultDisplay().getRotation();
        int degrees = screen == Surface.ROTATION_90 ? 90 : screen == Surface.ROTATION_180 ? 180
                : screen == Surface.ROTATION_270 ? 270 : 0;
        return info.facing == Camera.CameraInfo.CAMERA_FACING_FRONT
                ? (360 - (info.orientation + degrees) % 360) % 360 : (info.orientation - degrees + 360) % 360;
    }

    private void frame(byte[] data, Camera from) {
        if (from != camera) return;
        Camera.Size z = from.getParameters().getPreviewSize();
        decoder.execute(() -> {
            String text = QrCode.decode(data, z.width, z.height);
            String key = text == null ? null : OneTimeCode.parseKey(text);
            runOnUiThread(() -> {
                if (camera == null) return;
                if (key == null) { camera.setOneShotPreviewCallback(this::frame); return; }
                setResult(RESULT_OK, new Intent().putExtra(KEY, key));
                finish();
            });
        });
    }

    private void stop() {
        if (camera == null) return;
        camera.stopPreview();
        camera.release();
        camera = null;
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) start();
        else finish();
    }

    @Override
    protected void onPause() {
        stop();
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (((SurfaceView) findViewById(R.id.preview)).getHolder().getSurface().isValid()) start();
    }

    @Override
    protected void onDestroy() {
        decoder.shutdown();
        super.onDestroy();
    }
}
