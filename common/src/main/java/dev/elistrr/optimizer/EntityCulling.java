package dev.elistrr.optimizer;

import java.util.Locale;

public final class EntityCulling {
    public interface Blocks {
        boolean solid(Object world, int x, int y, int z);
    }

    private static final long HIDDEN_INTERVAL_NS = 10000000L;
    private static final long VISIBLE_INTERVAL_NS = 50000000L;
    private static final long STREAK_TIMEOUT_NS = 500000000L;
    private static final long HIDDEN_MAX_AGE_NS = 100000000L;
    private static final long BLOCK_AGE_NS = 50000000L;
    private static final long BUDGET_CAP_NS = 1500000L;
    private static final int BUDGET_DIVISOR = 25;
    private static final long SAVED_PER_HIDDEN_NS = 1500L;
    private static final int CHECKS_TO_HIDE = 6;
    private static final double NEAR = 3.0;
    private static final double POINT_SPACING = 0.8;
    private static final double INNER = 0.42;
    private static final int CACHE_SIZE = 1 << 15;

    private static final long[] CACHE_KEYS = new long[CACHE_SIZE];
    private static final int[] CACHE_VALUES = new int[CACHE_SIZE];
    private static int epoch = 1;
    private static long epochStartNs;
    private static Object cacheWorld;
    private static long budgetNs;
    private static long lastRefillNs;

    private static long statSeen;
    private static long statHidden;
    private static long statTilesSeen;
    private static long statTilesHidden;
    private static long statCheckNs;

    private EntityCulling() {
    }

    public static boolean isDue(CullState s) {
        long age = System.nanoTime() - s.lastCheckNs;
        return s.lastCheckNs == 0L || age >= (s.hidden ? HIDDEN_INTERVAL_NS : VISIBLE_INTERVAL_NS);
    }

    public static boolean isHidden(CullState s) {
        return s.hidden;
    }

    public static void count(boolean tile, boolean hidden) {
        if (hidden) {
            budgetNs += SAVED_PER_HIDDEN_NS;
        }
        if (tile) {
            statTilesSeen++;
            statTilesHidden += hidden ? 1 : 0;
        } else {
            statSeen++;
            statHidden += hidden ? 1 : 0;
        }
    }

    public static String takeStats(int frames, long totalNs) {
        String out = String.format(
            Locale.ROOT,
            "hidden entities=%.1f/%.1f tiles=%.1f/%.1f checks=%.2f%%",
            (double) statHidden / frames,
            (double) statSeen / frames,
            (double) statTilesHidden / frames,
            (double) statTilesSeen / frames,
            statCheckNs * 100.0 / totalNs
        );
        resetStats();
        return out;
    }

    public static void resetStats() {
        statSeen = 0L;
        statHidden = 0L;
        statTilesSeen = 0L;
        statTilesHidden = 0L;
        statCheckNs = 0L;
    }

    public static boolean check(
        CullState s, Blocks blocks, Object world,
        double camX, double camY, double camZ,
        double minX, double minY, double minZ,
        double maxX, double maxY, double maxZ
    ) {
        long now = System.nanoTime();
        budgetNs = Math.min(BUDGET_CAP_NS, budgetNs + (now - lastRefillNs) / BUDGET_DIVISOR);
        lastRefillNs = now;
        if (budgetNs <= (s.hidden ? -BUDGET_CAP_NS : 0L)) {
            if (s.hidden && now - s.lastCheckNs > HIDDEN_MAX_AGE_NS) {
                show(s);
            }
            return s.hidden;
        }
        if (now - epochStartNs > BLOCK_AGE_NS || world != cacheWorld) {
            epoch++;
            epochStartNs = now;
            cacheWorld = world;
        }
        if (now - s.lastCheckNs > STREAK_TIMEOUT_NS) {
            s.blocked = 0;
        }
        s.lastCheckNs = now;
        s.checks++;
        if (isNear(camX, camY, camZ, minX, minY, minZ, maxX, maxY, maxZ)
            || solid(blocks, world, floor(camX), floor(camY), floor(camZ))
            || anyFree(s, blocks, world, camX, camY, camZ, minX, minY, minZ, maxX, maxY, maxZ)) {
            show(s);
        } else if (!s.hidden && ++s.blocked >= CHECKS_TO_HIDE) {
            s.hidden = true;
        }
        long spent = System.nanoTime() - now;
        budgetNs -= spent;
        statCheckNs += spent;
        return s.hidden;
    }

    private static void show(CullState s) {
        s.hidden = false;
        s.blocked = 0;
    }

    public static void forgetWorld() {
        cacheWorld = null;
    }

    private static boolean isNear(
        double camX, double camY, double camZ,
        double minX, double minY, double minZ,
        double maxX, double maxY, double maxZ
    ) {
        double dx = Math.max(0.0, Math.max(minX - camX, camX - maxX));
        double dy = Math.max(0.0, Math.max(minY - camY, camY - maxY));
        double dz = Math.max(0.0, Math.max(minZ - camZ, camZ - maxZ));
        return dx * dx + dy * dy + dz * dz < NEAR * NEAR;
    }

    private static boolean anyFree(
        CullState s, Blocks blocks, Object world,
        double camX, double camY, double camZ,
        double minX, double minY, double minZ,
        double maxX, double maxY, double maxZ
    ) {
        double sx = maxX - minX;
        double sy = maxY - minY;
        double sz = maxZ - minZ;
        if (s.hasFree && isFree(blocks, world, camX, camY, camZ, minX + s.freeX * sx, minY + s.freeY * sy, minZ + s.freeZ * sz)) {
            return true;
        }
        s.hasFree = false;
        double up = shift(s.checks, 0.754878);
        double side = shift(s.checks, 0.569840);
        int nx = points(sx);
        int ny = points(sy);
        int nz = points(sz);
        if (camX < minX || camX > maxX) {
            double fx = camX < minX ? 0.0 : 1.0;
            for (int i = 0; i < ny; i++) {
                for (int j = 0; j < nz; j++) {
                    if (tryPoint(s, blocks, world, camX, camY, camZ, minX, minY, minZ, sx, sy, sz, fx, part(i, ny, up), part(j, nz, side))) {
                        return true;
                    }
                }
            }
        }
        if (camZ < minZ || camZ > maxZ) {
            double fz = camZ < minZ ? 0.0 : 1.0;
            for (int i = 0; i < ny; i++) {
                for (int j = 0; j < nx; j++) {
                    if (tryPoint(s, blocks, world, camX, camY, camZ, minX, minY, minZ, sx, sy, sz, part(j, nx, side), part(i, ny, up), fz)) {
                        return true;
                    }
                }
            }
        }
        if (camY < minY || camY > maxY) {
            double fy = camY < minY ? 0.0 : 1.0;
            for (int i = 0; i < nx; i++) {
                for (int j = 0; j < nz; j++) {
                    if (tryPoint(s, blocks, world, camX, camY, camZ, minX, minY, minZ, sx, sy, sz, part(i, nx, up), fy, part(j, nz, side))) {
                        return true;
                    }
                }
            }
        }
        double ix = Math.min(0.5, INNER / sx);
        double iy = Math.min(0.5, INNER / sy);
        double iz = Math.min(0.5, INNER / sz);
        for (int i = s.checks & 1; i < 8; i += 2) {
            int c = i ^ (i >> 1 & 1) ^ (i >> 2 & 1);
            double fx = (c & 1) == 0 ? ix : 1.0 - ix;
            double fy = (c & 2) == 0 ? iy : 1.0 - iy;
            double fz = (c & 4) == 0 ? iz : 1.0 - iz;
            if (tryPoint(s, blocks, world, camX, camY, camZ, minX, minY, minZ, sx, sy, sz, fx, fy, fz)) {
                return true;
            }
        }
        double rx = ix + (1.0 - 2.0 * ix) * (s.checks * 0.819173 % 1.0);
        double ry = iy + (1.0 - 2.0 * iy) * (s.checks * 0.671044 % 1.0);
        double rz = iz + (1.0 - 2.0 * iz) * (s.checks * 0.549700 % 1.0);
        return tryPoint(s, blocks, world, camX, camY, camZ, minX, minY, minZ, sx, sy, sz, 0.5, 0.5, 0.5)
            || tryPoint(s, blocks, world, camX, camY, camZ, minX, minY, minZ, sx, sy, sz, rx, ry, rz);
    }

    private static int points(double size) {
        return Math.max(2, Math.min(8, (int) Math.ceil(size / POINT_SPACING) + 1));
    }

    private static double shift(int n, double step) {
        return (n * step % 1.0 - 0.5) * 0.8;
    }

    private static double part(int i, int n, double shift) {
        return i == 0 ? 0.0 : i == n - 1 ? 1.0 : (i + shift) / (n - 1);
    }

    private static boolean tryPoint(
        CullState s, Blocks blocks, Object world,
        double camX, double camY, double camZ,
        double minX, double minY, double minZ,
        double sx, double sy, double sz,
        double fx, double fy, double fz
    ) {
        if (!isFree(blocks, world, camX, camY, camZ, minX + fx * sx, minY + fy * sy, minZ + fz * sz)) {
            return false;
        }
        s.hasFree = true;
        s.freeX = fx;
        s.freeY = fy;
        s.freeZ = fz;
        return true;
    }

    private static boolean isFree(
        Blocks blocks, Object world,
        double x0, double y0, double z0,
        double x1, double y1, double z1
    ) {
        int x = floor(x0);
        int y = floor(y0);
        int z = floor(z0);
        double dx = x1 - x0;
        double dy = y1 - y0;
        double dz = z1 - z0;
        double stepX = dx == 0.0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / dx);
        double stepY = dy == 0.0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / dy);
        double stepZ = dz == 0.0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / dz);
        double nextX = dx == 0.0 ? Double.POSITIVE_INFINITY : (dx > 0.0 ? x + 1 - x0 : x0 - x) * stepX;
        double nextY = dy == 0.0 ? Double.POSITIVE_INFINITY : (dy > 0.0 ? y + 1 - y0 : y0 - y) * stepY;
        double nextZ = dz == 0.0 ? Double.POSITIVE_INFINITY : (dz > 0.0 ? z + 1 - z0 : z0 - z) * stepZ;
        int left = Math.abs(floor(x1) - x) + Math.abs(floor(y1) - y) + Math.abs(floor(z1) - z);
        for (; left > 0; left--) {
            if (nextX <= nextY && nextX <= nextZ) {
                x += dx > 0.0 ? 1 : -1;
                nextX += stepX;
            } else if (nextY <= nextZ) {
                y += dy > 0.0 ? 1 : -1;
                nextY += stepY;
            } else {
                z += dz > 0.0 ? 1 : -1;
                nextZ += stepZ;
            }
            if (solid(blocks, world, x, y, z)) {
                return false;
            }
        }
        return true;
    }

    private static boolean solid(Blocks blocks, Object world, int x, int y, int z) {
        if (y < 0 || y > 255) {
            return false;
        }
        long key = (x & 0x3FFFFFFL) << 34 | (z & 0x3FFFFFFL) << 8 | y;
        int slot = (int) (key * 0x9E3779B97F4A7C15L >>> 49);
        int value = CACHE_VALUES[slot];
        if (CACHE_KEYS[slot] == key && value >> 1 == epoch) {
            return (value & 1) != 0;
        }
        boolean solid = blocks.solid(world, x, y, z);
        CACHE_KEYS[slot] = key;
        CACHE_VALUES[slot] = epoch << 1 | (solid ? 1 : 0);
        return solid;
    }

    private static int floor(double d) {
        int i = (int) d;
        return d < i ? i - 1 : i;
    }
}