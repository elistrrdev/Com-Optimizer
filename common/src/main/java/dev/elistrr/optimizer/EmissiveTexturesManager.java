package dev.elistrr.optimizer;

import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

public final class EmissiveTexturesManager {
    private static String suffix = "_e";
    private static final Map<String, String> EMISSIVE_MAP = new HashMap<String, String>();
    private static final ThreadLocal<String> LAST_BOUND_EMISSIVE = new ThreadLocal<String>();

    private EmissiveTexturesManager() {
    }

    public static synchronized void reload() {
        EMISSIVE_MAP.clear();
        suffix = "_e";
        Properties p = PackResourceReader.readProperties("assets/minecraft/optifine/emissive.properties");
        if (p == null) {
            p = PackResourceReader.readProperties("assets/minecraft/mcpatcher/emissive.properties");
        }
        if (p != null) {
            String s = p.getProperty("suffix.emissive");
            if (s != null && !s.trim().isEmpty()) {
                suffix = s.trim();
            }
        }
        OptimizerDebug.log("EmissiveTextures reloaded suffix=" + suffix);
    }

    public static String getSuffix() {
        return suffix;
    }

    public static void recordBoundTexture(String resourcePath) {
        if (!OptimizerConfig.get().emissiveTextures || resourcePath == null || !resourcePath.endsWith(".png")) {
            return;
        }
        if (resourcePath.endsWith(suffix + ".png")) {
            return;
        }
        String found = getEmissivePath(resourcePath);
        if (found != null) {
            LAST_BOUND_EMISSIVE.set(found);
        } else {
            LAST_BOUND_EMISSIVE.remove();
        }
    }

    public static String consumeLastEmissive() {
        String s = LAST_BOUND_EMISSIVE.get();
        LAST_BOUND_EMISSIVE.remove();
        return s;
    }

    public static void clearLast() {
        LAST_BOUND_EMISSIVE.remove();
    }

    public static String getEmissivePath(String resourcePath) {
        if (!OptimizerConfig.get().emissiveTextures || resourcePath == null || !resourcePath.endsWith(".png")) {
            return null;
        }
        if (resourcePath.endsWith(suffix + ".png")) {
            return null;
        }
        synchronized (EmissiveTexturesManager.class) {
            if (EMISSIVE_MAP.containsKey(resourcePath)) {
                return EMISSIVE_MAP.get(resourcePath);
            }
        }
        String candidate = resourcePath.substring(0, resourcePath.length() - 4) + suffix + ".png";
        String result = PackResourceReader.exists(candidate) ? candidate : null;
        synchronized (EmissiveTexturesManager.class) {
            EMISSIVE_MAP.put(resourcePath, result);
        }
        return result;
    }
}