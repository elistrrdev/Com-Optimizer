package dev.elistrr.optimizer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;

public final class DynamicLights {
    private static final int SECTIONS_HIGH = 16;
    private static final LinkedHashSet<Section> CHANGED = new LinkedHashSet<Section>();
    private static volatile Light light;
    private static long lastUpdateMs = 0L;

    private DynamicLights() {
    }

    public static boolean shouldUpdate(int mode) {
        if (mode <= 0) {
            move(0, 0, 0, 0);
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

    public static void forgetWorld() {
        light = null;
        CHANGED.clear();
    }

    public static void move(double x, double y, double z, int level) {
        Light old = light;
        if (old == null && level <= 0) {
            return;
        }
        Light next = level <= 0 ? null : new Light((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z), level);
        if (old != null && old.same(next)) {
            return;
        }
        light = next;
        List<Section> touched = new ArrayList<Section>();
        addTouched(next, touched);
        addTouched(old, touched);
        CHANGED.addAll(touched);
    }

    public static int[] nextChanged() {
        Iterator<Section> it = CHANGED.iterator();
        if (!it.hasNext()) {
            return null;
        }
        Section s = it.next();
        it.remove();
        return new int[]{(s.x << 4) + 8, (s.y << 4) + 8, (s.z << 4) + 8};
    }

    private static void addTouched(final Light from, List<Section> out) {
        if (from == null) {
            return;
        }
        int reach = from.level + 1;
        List<Section> found = new ArrayList<Section>();
        for (int x = (from.x - reach) >> 4; x <= (from.x + reach) >> 4; x++) {
            for (int z = (from.z - reach) >> 4; z <= (from.z + reach) >> 4; z++) {
                for (int y = Math.max(0, (from.y - reach) >> 4); y <= Math.min(SECTIONS_HIGH - 1, (from.y + reach) >> 4); y++) {
                    Section s = new Section(x, y, z);
                    if (s.distanceSq(from) < reach * reach) {
                        found.add(s);
                    }
                }
            }
        }
        Collections.sort(found, new Comparator<Section>() {
            @Override
            public int compare(Section a, Section b) {
                return Integer.compare(a.distanceSq(from), b.distanceSq(from));
            }
        });
        out.addAll(found);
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

    public static int levelAt(int x, int y, int z) {
        Light from = light;
        if (from == null) {
            return 0;
        }
        int dx = x - from.x;
        int dy = y - from.y;
        int dz = z - from.z;
        int distSq = dx * dx + dy * dy + dz * dz;
        if (distSq >= from.level * from.level) {
            return 0;
        }
        return from.level - (int) Math.sqrt(distSq);
    }

    public static boolean brighter(int packed, int level) {
        return level > ((packed >> 4) & 15);
    }

    public static int withLevel(int packed, int level) {
        return (packed & ~0xF0) | (level << 4);
    }

    private static final class Light {
        final int x;
        final int y;
        final int z;
        final int level;

        Light(int x, int y, int z, int level) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.level = level;
        }

        boolean same(Light other) {
            return other != null && other.x == x && other.y == y && other.z == z && other.level == level;
        }
    }

    private static final class Section {
        final int x;
        final int y;
        final int z;

        Section(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        int distanceSq(Light from) {
            int dx = outside(from.x, x << 4);
            int dy = outside(from.y, y << 4);
            int dz = outside(from.z, z << 4);
            return dx * dx + dy * dy + dz * dz;
        }

        private static int outside(int pos, int min) {
            return Math.max(0, Math.max(min - pos, pos - min - 15));
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Section && ((Section) o).x == x && ((Section) o).y == y && ((Section) o).z == z;
        }

        @Override
        public int hashCode() {
            return (x * 31 + z) * 31 + y;
        }
    }
}