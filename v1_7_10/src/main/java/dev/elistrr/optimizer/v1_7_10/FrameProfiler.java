package dev.elistrr.optimizer.v1_7_10;

import dev.elistrr.optimizer.OptimizerDebug;

public final class FrameProfiler {
    private static long worldStartNs;
    private static long entStartNs;
    private static long entNs;
    private static long tickStartNs;
    private static long lastTickNs;
    private static long lastLogMs;

    private FrameProfiler() {
    }

    public static void beginTick() {
        tickStartNs = System.nanoTime();
    }

    public static void endTick() {
        lastTickNs = System.nanoTime() - tickStartNs;
    }

    public static void beginWorld() {
        worldStartNs = System.nanoTime();
        entNs = 0L;
    }

    public static void beginEntities() {
        entStartNs = System.nanoTime();
    }

    public static void endEntities() {
        entNs += System.nanoTime() - entStartNs;
    }

    public static void endWorld() {
        long worldNs = System.nanoTime() - worldStartNs;
        long worldMs = worldNs / 1000000L;
        if (worldMs > 50L) {
            long now = System.currentTimeMillis();
            if (now - lastLogMs > 500L) {
                lastLogMs = now;
                OptimizerDebug.log(
                    "1.7.10 slowFrame world=" + worldMs
                        + "ms ent=" + (entNs / 1000000L)
                        + "ms tick=" + (lastTickNs / 1000000L) + "ms"
                );
            }
        }
    }
}