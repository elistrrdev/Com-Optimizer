package dev.elistrr.optimizer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class SpriteIndex {
    public static final class Entry {
        public final Object sprite;
        public final String name;
        public final String tile;
        public final float minU;
        public final float maxU;
        public final float minV;
        public final float maxV;

        public Entry(Object sprite, String name, float minU, float maxU, float minV, float maxV) {
            this.sprite = sprite;
            this.name = shortName(name);
            this.tile = this.name.startsWith("blocks/") ? this.name.substring(7) : this.name;
            this.minU = minU;
            this.maxU = maxU;
            this.minV = minV;
            this.maxV = maxV;
        }
    }

    private static final int GRID = 64;
    private final List<Entry>[] cells;
    private final Map<String, Entry> byName = new HashMap<String, Entry>();

    @SuppressWarnings("unchecked")
    public SpriteIndex(List<Entry> entries) {
        cells = (List<Entry>[]) new List<?>[GRID * GRID];
        for (Entry e : entries) {
            byName.put(e.name, e);
            int x1 = cell(e.maxU - 1.0e-6f);
            int y1 = cell(e.maxV - 1.0e-6f);
            for (int y = cell(e.minV); y <= y1; y++) {
                for (int x = cell(e.minU); x <= x1; x++) {
                    List<Entry> list = cells[y * GRID + x];
                    if (list == null) {
                        list = new ArrayList<Entry>(2);
                        cells[y * GRID + x] = list;
                    }
                    list.add(e);
                }
            }
        }
    }

    private static int cell(float v) {
        return Math.max(0, Math.min(GRID - 1, (int) (v * GRID)));
    }

    public static String shortName(String name) {
        return name.startsWith("minecraft:") ? name.substring(10) : name;
    }

    public Entry find(float u, float v) {
        List<Entry> list = cells[cell(v) * GRID + cell(u)];
        if (list != null) {
            for (int i = 0; i < list.size(); i++) {
                Entry e = list.get(i);
                if (u >= e.minU && u <= e.maxU && v >= e.minV && v <= e.maxV) {
                    return e;
                }
            }
        }
        return null;
    }

    public Entry get(String name) {
        return byName.get(name);
    }
}