package io.github.l1ve709.phoneguard;

/** Decides from accelerometer samples whether a phone that was put down is being moved. */
public final class MotionDetector {
    private static final long SETTLE_MS = 10000;
    private static final float THRESHOLD = 1.5f;
    private static final int NEEDED = 3;

    private long start = -1;
    private float x, y, z;
    private int hits;

    /** Feeds one sample; returns true once movement is certain. */
    public boolean sample(float ax, float ay, float az, long nowMs) {
        if (start < 0) start = nowMs;
        if (nowMs - start < SETTLE_MS) {
            // Leave time to put the phone down; the last sample becomes the rest position
            x = ax; y = ay; z = az;
            return false;
        }
        float dx = ax - x, dy = ay - y, dz = az - z;
        hits = Math.sqrt(dx * dx + dy * dy + dz * dz) > THRESHOLD ? hits + 1 : 0;
        return hits >= NEEDED;
    }
}
