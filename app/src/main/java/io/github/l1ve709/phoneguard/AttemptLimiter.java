package io.github.l1ve709.phoneguard;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

/** Counts failures per key in a sliding time window. */
public final class AttemptLimiter {
    private final int max;
    private final long windowMs;
    private final Map<String, Deque<Long>> failures = new HashMap<>();

    public AttemptLimiter(int max, long windowMs) {
        this.max = max;
        this.windowMs = windowMs;
    }

    public synchronized boolean blocked(String key, long now) {
        return recent(key, now) >= max;
    }

    /** Records a failure and returns the number of failures in the window. */
    public synchronized int fail(String key, long now) {
        recent(key, now);
        Deque<Long> q = failures.get(key);
        if (q == null) failures.put(key, q = new ArrayDeque<>());
        q.addLast(now);
        return q.size();
    }

    public synchronized void reset(String key) { failures.remove(key); }

    private int recent(String key, long now) {
        Deque<Long> q = failures.get(key);
        if (q == null) return 0;
        while (!q.isEmpty() && now - q.peekFirst() >= windowMs) q.removeFirst();
        if (q.isEmpty()) failures.remove(key);
        return q.size();
    }
}
