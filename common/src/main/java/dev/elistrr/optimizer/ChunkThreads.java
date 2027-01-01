package dev.elistrr.optimizer;

public final class ChunkThreads {
    private static final int MIN_WORKERS = 2;
    private static final int MAX_WORKERS = 6;
    private static final int MIN_BUFFERS = 5;
    private static final long MEMORY_PER_BUFFER = 128L * 1024L * 1024L;
    private static final int WORKERS;
    private static final int BUFFERS;

    static {
        int cores = Runtime.getRuntime().availableProcessors();
        long memory = Runtime.getRuntime().maxMemory();
        BUFFERS = buffers(cores, memory);
        WORKERS = workers(cores, memory);
        OptimizerDebug.log("chunk threads=" + WORKERS + " buffers=" + BUFFERS + " cores=" + cores + " memory=" + memory / 1048576L + "MB");
    }

    private ChunkThreads() {
    }

    public static int workers() {
        return WORKERS;
    }

    public static int buffers() {
        return BUFFERS;
    }

    static int workers(int cores, long memory) {
        return Math.min(wanted(cores), buffers(cores, memory) / 2);
    }

    static int buffers(int cores, long memory) {
        long fits = Math.max(MIN_BUFFERS, memory / MEMORY_PER_BUFFER);
        return (int) Math.min(wanted(cores) * 2 + 1, fits);
    }

    private static int wanted(int cores) {
        return Math.max(MIN_WORKERS, Math.min(MAX_WORKERS, (cores - 2) / 2));
    }
}