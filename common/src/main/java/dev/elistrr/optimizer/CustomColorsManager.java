package dev.elistrr.optimizer;

import java.awt.image.BufferedImage;
import java.util.Properties;

public final class CustomColorsManager {
    private static int lilypadColor = -1;
    private static int fogNether = -1;
    private static int fogEnd = -1;
    private static int skyEnd = -1;
    private static int underwaterColor = -1;
    private static int[] grassMap = null;
    private static int[] foliageMap = null;
    private static int[] waterMap = null;
    private static int[] sky0Map = null;
    private static int[] fog0Map = null;
    private static int grassW = 0;
    private static int foliageW = 0;
    private static int waterW = 0;
    private static int sky0W = 0;
    private static int fog0W = 0;

    private CustomColorsManager() {
    }

    public static void reload() {
        lilypadColor = -1;
        fogNether = -1;
        fogEnd = -1;
        skyEnd = -1;
        underwaterColor = -1;
        grassMap = null;
        foliageMap = null;
        waterMap = null;
        sky0Map = null;
        fog0Map = null;

        Properties p = PackResourceReader.readProperties("assets/minecraft/optifine/color.properties");
        if (p == null) {
            p = PackResourceReader.readProperties("assets/minecraft/mcpatcher/color.properties");
        }
        if (p != null) {
            lilypadColor = parseHex(p.getProperty("lilypad"));
            fogNether = parseHex(p.getProperty("fog.nether"));
            fogEnd = parseHex(p.getProperty("fog.end"));
            skyEnd = parseHex(p.getProperty("sky.end"));
            underwaterColor = parseHex(p.getProperty("underwater"));
            if (underwaterColor < 0) {
                underwaterColor = parseHex(p.getProperty("fog.underwater"));
            }
        }
        BufferedImage gi = readColormap("grass.png");
        if (gi != null && gi.getWidth() >= 256 && gi.getHeight() >= 256) {
            grassW = gi.getWidth();
            grassMap = gi.getRGB(0, 0, gi.getWidth(), gi.getHeight(), null, 0, gi.getWidth());
        }
        BufferedImage fi = readColormap("foliage.png");
        if (fi != null && fi.getWidth() >= 256 && fi.getHeight() >= 256) {
            foliageW = fi.getWidth();
            foliageMap = fi.getRGB(0, 0, fi.getWidth(), fi.getHeight(), null, 0, fi.getWidth());
        }
        BufferedImage wi = readColormap("water.png");
        if (wi != null && wi.getWidth() >= 256 && wi.getHeight() >= 256) {
            waterW = wi.getWidth();
            waterMap = wi.getRGB(0, 0, wi.getWidth(), wi.getHeight(), null, 0, wi.getWidth());
        }
        BufferedImage si = readColormap("sky0.png");
        if (si != null && si.getWidth() >= 256 && si.getHeight() >= 256) {
            sky0W = si.getWidth();
            sky0Map = si.getRGB(0, 0, si.getWidth(), si.getHeight(), null, 0, si.getWidth());
        }
        BufferedImage fgi = readColormap("fog0.png");
        if (fgi != null && fgi.getWidth() >= 256 && fgi.getHeight() >= 256) {
            fog0W = fgi.getWidth();
            fog0Map = fgi.getRGB(0, 0, fgi.getWidth(), fgi.getHeight(), null, 0, fgi.getWidth());
        }
        OptimizerDebug.log("CustomColors reloaded water=" + (waterMap != null) + " grass=" + (grassMap != null) + " foliage=" + (foliageMap != null) + " sky0=" + (sky0Map != null));
    }

    public static int getLilypadColor(int fallback) {
        return OptimizerConfig.get().customColors && lilypadColor >= 0 ? lilypadColor : fallback;
    }

    public static int getFogNetherColor() {
        return OptimizerConfig.get().customColors ? fogNether : -1;
    }

    public static int getFogEndColor() {
        return OptimizerConfig.get().customColors ? fogEnd : -1;
    }

    public static int getSkyEndColor() {
        return OptimizerConfig.get().customColors ? skyEnd : -1;
    }

    public static int getUnderwaterColor() {
        return OptimizerConfig.get().customColors ? underwaterColor : -1;
    }

    public static int sampleWaterColor(float temp, float rain, int fallback) {
        if (!OptimizerConfig.get().customColors || waterMap == null) {
            return fallback;
        }
        return sample(waterMap, waterW, temp, rain);
    }

    public static int sampleGrassColor(float temp, float rain, int fallback) {
        if (!OptimizerConfig.get().customColors || grassMap == null) {
            return fallback;
        }
        return sample(grassMap, grassW, temp, rain);
    }

    public static int sampleFoliageColor(float temp, float rain, int fallback) {
        if (!OptimizerConfig.get().customColors || foliageMap == null) {
            return fallback;
        }
        return sample(foliageMap, foliageW, temp, rain);
    }

    public static int sampleSky0Color(float temp, float rain) {
        if (!OptimizerConfig.get().customColors || sky0Map == null) {
            return -1;
        }
        return sample(sky0Map, sky0W, temp, rain);
    }

    public static int sampleFog0Color(float temp, float rain) {
        if (!OptimizerConfig.get().customColors || fog0Map == null) {
            return -1;
        }
        return sample(fog0Map, fog0W, temp, rain);
    }

    private static int sample(int[] pixels, int size, float temp, float rain) {
        float t = Math.max(0.0f, Math.min(1.0f, temp));
        float r = Math.max(0.0f, Math.min(1.0f, rain)) * t;
        int x = (int) ((1.0f - t) * (float) (size - 1));
        int y = (int) ((1.0f - r) * (float) (size - 1));
        int idx = y * size + x;
        if (idx < 0 || idx >= pixels.length) {
            return -1;
        }
        return pixels[idx] & 0xFFFFFF;
    }

    private static BufferedImage readColormap(String name) {
        BufferedImage img = PackResourceReader.readImage("assets/minecraft/optifine/colormap/" + name);
        if (img == null) {
            img = PackResourceReader.readImage("assets/minecraft/mcpatcher/colormap/" + name);
        }
        return img;
    }

    private static int parseHex(String value) {
        if (value == null) {
            return -1;
        }
        String v = value.trim();
        if (v.startsWith("#")) {
            v = v.substring(1);
        }
        if (v.isEmpty()) {
            return -1;
        }
        try {
            return Integer.parseInt(v, 16) & 0xFFFFFF;
        } catch (NumberFormatException ignored) {
            return -1;
        }
    }
}