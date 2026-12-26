package dev.elistrr.optimizer;

public final class AllocationTracker {
    private static long lastCheckMs = 0L;
    private static long lastUsedBytes = -1L;
    private static long allocPerSecMb = 0L;

    private AllocationTracker() {
    }

    public static long getAllocationRateMb() {
        long now = System.currentTimeMillis();
        if (lastCheckMs == 0L) {
            lastCheckMs = now;
            Runtime rt = Runtime.getRuntime();
            lastUsedBytes = rt.totalMemory() - rt.freeMemory();
            return allocPerSecMb;
        }
        long elapsed = now - lastCheckMs;
        if (elapsed >= 1000L) {
            Runtime rt = Runtime.getRuntime();
            long used = rt.totalMemory() - rt.freeMemory();
            long delta = used - lastUsedBytes;
            if (delta > 0L) {
                allocPerSecMb = (delta * 1000L / elapsed) / (1024L * 1024L);
            }
            lastUsedBytes = used;
            lastCheckMs = now;
        }
        return allocPerSecMb;
    }
}