package dev.elistrr.optimizer;

public final class DynamicLights {
    private static final int MAX_SOURCES = 32;
    private static final double[] SRC_X = new double[MAX_SOURCES];
    private static final double[] SRC_Y = new double[MAX_SOURCES];
    private static final double[] SRC_Z = new double[MAX_SOURCES];
    private static final int[] SRC_LVL = new int[MAX_SOURCES];
    private static volatile int srcCount = 0;
    private static long lastUpdateMs = 0L;

    private DynamicLights() {
    }

    public static boolean shouldUpdate(int mode) {
        if (mode <= 0) {
            if (srcCount != 0) {
                srcCount = 0;
            }
            return false;
        }
        long now = System.currentTimeMillis();
        long interval = mode == 1 ? 500L : 50L;
        if (now - lastUpdateMs < interval) {
            return false;
        }
        lastUpdateMs = now;
        return true;
    }

    public static void clear() {
        srcCount = 0;
    }

    public static void setSources(double[] xs, double[] ys, double[] zs, int[] lvls, int count) {
        int n = Math.min(count, MAX_SOURCES);
        for (int i = 0; i < n; i++) {
            SRC_X[i] = xs[i];
            SRC_Y[i] = ys[i];
            SRC_Z[i] = zs[i];
            SRC_LVL[i] = lvls[i];
        }
        srcCount = n;
    }

    public static int itemLightLevel(String unlocalizedOrName) {
        if (unlocalizedOrName == null || unlocalizedOrName.isEmpty()) {
            return 0;
        }
        String s = unlocalizedOrName.toLowerCase();
        if (s.contains("lava") && s.contains("bucket")) {
            return 15;
        }
        if (s.contains("glowstone")) {
            return s.contains("dust") ? 8 : 15;
        }
        if (s.contains("sea_lantern") || s.contains("sealantern")) {
            return 15;
        }
        if (s.contains("litpumpkin") || s.contains("lit_pumpkin") || s.contains("jack")) {
            return 15;
        }
        if (s.contains("beacon")) {
            return 15;
        }
        if (s.contains("redstone") && s.contains("torch")) {
            return 7;
        }
        if (s.contains("torch")) {
            return 14;
        }
        if (s.contains("blaze_rod") || s.contains("blazerod")) {
            return 10;
        }
        if (s.contains("blaze_powder") || s.contains("blazepowder")) {
            return 8;
        }
        if (s.contains("magmacream") || s.contains("magma_cream")) {
            return 8;
        }
        if (s.contains("prismarine_crystals") || s.contains("prismarinecrystals")) {
            return 8;
        }
        if (s.contains("nether_star") || s.contains("netherstar")) {
            return 10;
        }
        return 0;
    }

    public static int getBlockLightAt(int bx, int by, int bz) {
        int count = srcCount;
        if (count == 0) {
            return 0;
        }
        double cx = bx + 0.5;
        double cy = by + 0.5;
        double cz = bz + 0.5;
        int best = 0;
        for (int i = 0; i < count; i++) {
            int lvl = SRC_LVL[i];
            if (lvl <= best) {
                continue;
            }
            double dx = cx - SRC_X[i];
            double dy = cy - SRC_Y[i];
            double dz = cz - SRC_Z[i];
            double distSq = dx * dx + dy * dy + dz * dz;
            double maxDist = lvl - best;
            if (distSq >= maxDist * maxDist) {
                continue;
            }
            int eff = lvl - (int) Math.sqrt(distSq);
            if (eff > best) {
                best = eff;
            }
        }
        return best;
    }

    public static int boostPackedLight(int packed, int bx, int by, int bz) {
        if (srcCount == 0) {
            return packed;
        }
        int dyn = getBlockLightAt(bx, by, bz);
        if (dyn <= 0) {
            return packed;
        }
        int curBlock = (packed >> 4) & 15;
        if (dyn > curBlock) {
            return (packed & ~0xF0) | (dyn << 4);
        }
        return packed;
    }
}