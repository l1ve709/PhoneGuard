package io.github.l1ve709.phoneguard;

import android.graphics.SurfaceTexture;
import android.hardware.Camera;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;

/** Takes one picture with the front camera. Blocks; call from a background thread. */
@SuppressWarnings("deprecation")
final class PhotoCapture {
    private PhotoCapture() { }

    static byte[] front() throws Exception {
        Camera.CameraInfo info = new Camera.CameraInfo();
        int id = -1;
        for (int i = 0; i < Camera.getNumberOfCameras() && id < 0; i++) {
            Camera.getCameraInfo(i, info);
            if (info.facing == Camera.CameraInfo.CAMERA_FACING_FRONT) id = i;
        }
        if (id < 0) throw new IllegalStateException("No front camera");

        Camera cam = Camera.open(id);
        SurfaceTexture surface = new SurfaceTexture(0);
        try {
            Camera.Parameters p = cam.getParameters();
            Camera.Size best = null;
            for (Camera.Size s : p.getSupportedPictureSizes()) {
                // Large enough to recognise a face, small enough for a mobile connection
                if (s.width <= 2000 && (best == null || s.width > best.width)) best = s;
            }
            if (best != null) p.setPictureSize(best.width, best.height);
            p.setRotation(info.orientation);
            p.setJpegQuality(85);
            cam.setParameters(p);
            cam.setPreviewTexture(surface); // no picture can be taken without a preview target
            cam.startPreview();
            Thread.sleep(900); // let the exposure settle
            ArrayBlockingQueue<byte[]> result = new ArrayBlockingQueue<>(1);
            cam.takePicture(null, null, (data, camera) -> { if (data != null) result.offer(data); });
            byte[] jpeg = result.poll(10, TimeUnit.SECONDS);
            if (jpeg == null) throw new IllegalStateException("Camera timeout");
            return jpeg;
        } finally {
            cam.release();
            surface.release();
        }
    }
}
