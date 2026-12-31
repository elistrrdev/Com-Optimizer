package dev.elistrr.optimizer;

import java.util.Arrays;
import java.util.Locale;

public final class FrameStats {
    private static final long WINDOW_NS = 5000000000L;
    private static long[] frames = new long[16384];
    private static int count = 0;
    private static long totalNs = 0L;
    private static long lastFrameNs = 0L;

    private FrameStats() {
    }

    public static void record(String tag, boolean playing) {
        if (!OptimizerDebug.isEnabled()) {
            return;
        }
        if (!playing) {
            reset();
            return;
        }
        long now = System.nanoTime();
        if (lastFrameNs == 0L) {
            lastFrameNs = now;
            return;
        }
        long ns = now - lastFrameNs;
        lastFrameNs = now;
        if (count == frames.length) {
            frames = Arrays.copyOf(frames, count * 2);
        }
        frames[count++] = ns;
        totalNs += ns;
        if (totalNs >= WINDOW_NS) {
            OptimizerDebug.log(tag + " " + summary(frames, count, totalNs) + " " + EntityCulling.takeStats(count, totalNs));
            reset();
        }
    }

    static String summary(long[] ns, int n, long total) {
        Arrays.sort(ns, 0, n);
        int slow = Math.max(1, n / 100);
        long slowNs = 0L;
        for (int i = n - slow; i < n; i++) {
            slowNs += ns[i];
        }
        return String.format(
            Locale.ROOT,
            "fps avg=%.0f slowest1%%=%.0f longestFrame=%.1fms",
            n * 1.0e9 / total,
            slow * 1.0e9 / slowNs,
            ns[n - 1] / 1.0e6
        );
    }

    private static void reset() {
        count = 0;
        totalNs = 0L;
        EntityCulling.resetStats();
        lastFrameNs = 0L;
    }
}