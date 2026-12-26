package dev.elistrr.optimizer;

import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

public final class NaturalTexturesManager {
    private static final int ROT_4 = 1;
    private static final int ROT_2 = 2;
    private static final int FLIP = 4;
    private static final Map<String, Integer> RULES = new HashMap<String, Integer>();

    private NaturalTexturesManager() {
    }

    public static synchronized void reload() {
        RULES.clear();
        loadDefaults();
        Properties p = PackResourceReader.readProperties("assets/minecraft/optifine/natural.properties");
        if (p == null) {
            p = PackResourceReader.readProperties("assets/minecraft/mcpatcher/natural.properties");
        }
        if (p != null) {
            for (String key : p.stringPropertyNames()) {
                String val = p.getProperty(key, "").trim().toUpperCase();
                RULES.put(key.trim().toLowerCase(), Integer.valueOf(parseMode(val)));
            }
        }
        OptimizerDebug.log("NaturalTextures reloaded rules=" + RULES.size());
    }

    private static void loadDefaults() {
        int r4f = ROT_4 | FLIP;
        int r2f = ROT_2 | FLIP;
        RULES.put("grass_top", Integer.valueOf(r4f));
        RULES.put("dirt", Integer.valueOf(r4f));
        RULES.put("stone", Integer.valueOf(r4f));
        RULES.put("sand", Integer.valueOf(r4f));
        RULES.put("gravel", Integer.valueOf(r4f));
        RULES.put("netherrack", Integer.valueOf(r4f));
        RULES.put("hellrock", Integer.valueOf(r4f));
        RULES.put("soul_sand", Integer.valueOf(r4f));
        RULES.put("hellsand", Integer.valueOf(r4f));
        RULES.put("snow", Integer.valueOf(r4f));
        RULES.put("bedrock", Integer.valueOf(r2f));
        RULES.put("obsidian", Integer.valueOf(r4f));
        RULES.put("end_stone", Integer.valueOf(r4f));
        RULES.put("whitestone", Integer.valueOf(r4f));
        RULES.put("clay", Integer.valueOf(r4f));
        RULES.put("mycelium_top", Integer.valueOf(r4f));
        RULES.put("dirt_podzol_top", Integer.valueOf(r4f));
        RULES.put("leaves_oak", Integer.valueOf(r2f));
        RULES.put("leaves_spruce", Integer.valueOf(r2f));
        RULES.put("leaves_birch", Integer.valueOf(r2f));
        RULES.put("leaves_jungle", Integer.valueOf(r2f));
        RULES.put("leaves_acacia", Integer.valueOf(r2f));
        RULES.put("leaves_big_oak", Integer.valueOf(r2f));
        RULES.put("leaves", Integer.valueOf(r2f));
    }

    public static int getTransform(String blockName, int x, int y, int z, int face) {
        if (!OptimizerConfig.get().naturalTextures || blockName == null) {
            return 0;
        }
        String key = blockName.toLowerCase();
        if ("grass".equals(key)) {
            if (face == 1) {
                key = "grass_top";
            } else {
                return 0;
            }
        } else if ("mycel".equals(key)) {
            if (face == 1) {
                key = "mycelium_top";
            } else {
                return 0;
            }
        }
        int mode;
        synchronized (NaturalTexturesManager.class) {
            if (RULES.isEmpty()) {
                loadDefaults();
            }
            Integer m = RULES.get(key);
            if (m == null || m.intValue() == 0) {
                return 0;
            }
            mode = m.intValue();
        }
        int h = hash(x, y, z, face);
        int rot = 0;
        if ((mode & ROT_4) != 0) {
            rot = h & 3;
        } else if ((mode & ROT_2) != 0) {
            rot = (h & 1) * 2;
        }
        boolean flip = (mode & FLIP) != 0 && ((h >> 2) & 1) != 0;
        return rot | (flip ? 4 : 0);
    }

    public static int getTransformForBlockId(int hash, int x, int y, int z, int face) {
        if (!OptimizerConfig.get().naturalTextures) {
            return 0;
        }
        int h = hash(x ^ hash, y, z, face);
        return h & 7;
    }

    public static void applyUvToQuad(int[] vertexData, int transform) {
        if (vertexData == null || vertexData.length < 28 || transform == 0) {
            return;
        }
        int step = vertexData.length / 4;
        int rot = transform & 3;
        boolean flip = (transform & 4) != 0;
        int[] u = new int[4];
        int[] v = new int[4];
        for (int i = 0; i < 4; i++) {
            int base = i * step;
            u[i] = vertexData[base + 4];
            v[i] = vertexData[base + 5];
        }
        if (flip) {
            int tu = u[0]; u[0] = u[3]; u[3] = tu;
            tu = u[1]; u[1] = u[2]; u[2] = tu;
            int tv = v[0]; v[0] = v[3]; v[3] = tv;
            tv = v[1]; v[1] = v[2]; v[2] = tv;
        }
        for (int i = 0; i < 4; i++) {
            int src = (i + rot) & 3;
            int base = i * step;
            vertexData[base + 4] = u[src];
            vertexData[base + 5] = v[src];
        }
    }

    private static int parseMode(String val) {
        int mode = 0;
        if (val.indexOf('4') >= 0) {
            mode |= ROT_4;
        } else if (val.indexOf('2') >= 0) {
            mode |= ROT_2;
        }
        if (val.indexOf('F') >= 0) {
            mode |= FLIP;
        }
        return mode;
    }

    private static int hash(int x, int y, int z, int f) {
        int h = x * 3129871 ^ z * 116129781 ^ y * 19349663 ^ f * 83492791;
        h = h * h * 42317861 + h * 11;
        return (h >>> 16) ^ h;
    }
}