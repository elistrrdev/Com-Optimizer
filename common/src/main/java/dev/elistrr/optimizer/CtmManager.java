package dev.elistrr.optimizer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

public final class CtmManager {
    private static final class CtmRule {
        String method;
        String[] matchTiles;
        String[] matchBlocks;
        int tileCount;
        int width = 1;
        int height = 1;
        int[] weights;
    }

    private static final Map<String, List<CtmRule>> BY_TILE = new HashMap<String, List<CtmRule>>();
    private static final Map<String, List<CtmRule>> BY_BLOCK = new HashMap<String, List<CtmRule>>();

    private CtmManager() {
    }

    public static synchronized void reload() {
        BY_TILE.clear();
        BY_BLOCK.clear();
        Map<String, Properties> all = PackResourceReader.readAllProperties(
            "assets/minecraft/optifine/ctm/",
            "assets/minecraft/mcpatcher/ctm/"
        );
        for (Map.Entry<String, Properties> e : all.entrySet()) {
            Properties p = e.getValue();
            String method = p.getProperty("method", "ctm").trim().toLowerCase();
            CtmRule r = new CtmRule();
            r.method = method;
            String mt = p.getProperty("matchTiles");
            if (mt != null && !mt.trim().isEmpty()) {
                r.matchTiles = mt.trim().toLowerCase().split("\\s+");
            }
            String mb = p.getProperty("matchBlocks");
            if (mb != null && !mb.trim().isEmpty()) {
                r.matchBlocks = mb.trim().toLowerCase().split("\\s+");
            }
            try {
                r.width = Math.max(1, Integer.parseInt(p.getProperty("width", "1").trim()));
                r.height = Math.max(1, Integer.parseInt(p.getProperty("height", "1").trim()));
            } catch (NumberFormatException ignored) {
            }
            r.tileCount = countTiles(p.getProperty("tiles", ""));
            r.weights = parseInts(p.getProperty("weights"));
            if (r.matchTiles != null) {
                for (int i = 0; i < r.matchTiles.length; i++) {
                    add(BY_TILE, r.matchTiles[i], r);
                }
            }
            if (r.matchBlocks != null) {
                for (int i = 0; i < r.matchBlocks.length; i++) {
                    add(BY_BLOCK, r.matchBlocks[i], r);
                }
            }
        }
        OptimizerDebug.log("CTM reloaded tileRules=" + BY_TILE.size() + " blockRules=" + BY_BLOCK.size());
    }

    public static synchronized boolean hasRules() {
        return OptimizerConfig.get().connectedTextures > 0 && (!BY_TILE.isEmpty() || !BY_BLOCK.isEmpty());
    }

    public static int resolveRepeatTile(String tileName, int x, int y, int z, int face) {
        if (OptimizerConfig.get().connectedTextures == 0 || tileName == null) {
            return -1;
        }
        List<CtmRule> list;
        synchronized (CtmManager.class) {
            list = BY_TILE.get(tileName.toLowerCase());
        }
        if (list == null || list.isEmpty()) {
            return -1;
        }
        CtmRule r = list.get(0);
        if ("fixed".equals(r.method)) {
            return 0;
        }
        if ("random".equals(r.method) && r.tileCount > 0) {
            int h = (x * 3129871 ^ z * 116129781 ^ y * 19349663) & 0x7FFFFFFF;
            return h % r.tileCount;
        }
        if ("repeat".equals(r.method) && r.width > 0 && r.height > 0) {
            int tx = ((x % r.width) + r.width) % r.width;
            int ty = ((z % r.height) + r.height) % r.height;
            return ty * r.width + tx;
        }
        return -1;
    }

    public static int resolveHorizontalIndex(boolean leftSame, boolean rightSame) {
        if (leftSame && rightSame) return 1;
        if (rightSame) return 0;
        if (leftSame) return 2;
        return 3;
    }

    public static int resolveVerticalIndex(boolean upSame, boolean downSame) {
        if (upSame && downSame) return 1;
        if (downSame) return 0;
        if (upSame) return 2;
        return 3;
    }

    private static void add(Map<String, List<CtmRule>> map, String key, CtmRule r) {
        List<CtmRule> list = map.get(key);
        if (list == null) {
            list = new ArrayList<CtmRule>();
            map.put(key, list);
        }
        list.add(r);
    }

    private static int countTiles(String spec) {
        if (spec == null || spec.trim().isEmpty()) {
            return 0;
        }
        int total = 0;
        String[] parts = spec.trim().split("\\s+");
        for (int i = 0; i < parts.length; i++) {
            String p = parts[i];
            int dash = p.indexOf('-');
            if (dash > 0) {
                try {
                    int a = Integer.parseInt(p.substring(0, dash));
                    int b = Integer.parseInt(p.substring(dash + 1));
                    total += Math.max(0, b - a + 1);
                    continue;
                } catch (NumberFormatException ignored) {
                }
            }
            total++;
        }
        return total;
    }

    private static int[] parseInts(String spec) {
        if (spec == null || spec.trim().isEmpty()) {
            return null;
        }
        String[] parts = spec.trim().split("\\s+");
        int[] out = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            try {
                out[i] = Integer.parseInt(parts[i]);
            } catch (NumberFormatException ignored) {
                out[i] = 1;
            }
        }
        return out;
    }
}