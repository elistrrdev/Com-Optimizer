package dev.elistrr.optimizer;

import java.util.Properties;

public final class CustomFontsManager {
    private static final float[] ASCII_WIDTHS = new float[256];
    private static final boolean[] HAS_OVERRIDE = new boolean[256];
    private static boolean hasAny = false;
    private static float offsetBold = -1.0f;

    private CustomFontsManager() {
    }

    public static synchronized void reload() {
        for (int i = 0; i < 256; i++) {
            HAS_OVERRIDE[i] = false;
            ASCII_WIDTHS[i] = 0.0f;
        }
        hasAny = false;
        offsetBold = -1.0f;
        Properties p = PackResourceReader.readProperties("assets/minecraft/optifine/font/ascii.properties");
        if (p == null) {
            p = PackResourceReader.readProperties("assets/minecraft/mcpatcher/font/ascii.properties");
        }
        if (p != null) {
            for (String key : p.stringPropertyNames()) {
                if (key.startsWith("width.")) {
                    try {
                        int id = Integer.parseInt(key.substring(6).trim());
                        float val = Float.parseFloat(p.getProperty(key).trim());
                        if (id >= 0 && id < 256 && val >= 0.0f && val <= 16.0f) {
                            ASCII_WIDTHS[id] = val;
                            HAS_OVERRIDE[id] = true;
                            hasAny = true;
                        }
                    } catch (NumberFormatException ignored) {
                    }
                } else if ("offsetBold".equals(key)) {
                    try {
                        offsetBold = Float.parseFloat(p.getProperty(key).trim());
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }
        OptimizerDebug.log("CustomFonts reloaded hasAny=" + hasAny + " offsetBold=" + offsetBold);
    }

    public static boolean applyToWidths(int[] charWidth) {
        if (!OptimizerConfig.get().customFonts || charWidth == null) {
            return false;
        }
        synchronized (CustomFontsManager.class) {
            if (!hasAny) {
                return false;
            }
            int limit = Math.min(256, charWidth.length);
            for (int i = 0; i < limit; i++) {
                if (HAS_OVERRIDE[i]) {
                    charWidth[i] = Math.round(ASCII_WIDTHS[i]);
                }
            }
            return true;
        }
    }

    public static float getOffsetBold(float fallback) {
        if (!OptimizerConfig.get().customFonts || offsetBold < 0.0f) {
            return fallback;
        }
        return offsetBold;
    }
}