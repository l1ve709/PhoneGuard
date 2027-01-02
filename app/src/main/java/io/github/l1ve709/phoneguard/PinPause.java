package io.github.l1ve709.phoneguard;

/** How long PIN input on the phone is paused. Uses the time since boot, which cannot be set like the clock. */
final class PinPause {
    private static final long MINUTE = 60000;

    private PinPause() { }

    /** Every third wrong PIN in a row: 1, 2, 4, 8, then 15 minutes. */
    static long after(int wrong) {
        return wrong % 3 != 0 ? 0 : Math.min(15, 1L << Math.min(wrong / 3 - 1, 4)) * MINUTE;
    }

    /** Remaining pause. After a restart the time since boot is smaller than the start, and the pause starts again. */
    static long left(long start, long length, long now) {
        return now < start ? length : Math.max(0, start + length - now);
    }
}
