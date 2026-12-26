package dev.elistrr.optimizer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

public final class RandomEntitiesManager {
    private static final Map<String, List<String>> VARIANTS = new HashMap<String, List<String>>();
    private static final ThreadLocal<Integer> CURRENT_ENTITY_HASH = new ThreadLocal<Integer>();

    private RandomEntitiesManager() {
    }

    public static synchronized void reload() {
        VARIANTS.clear();
        String[] bases = new String[]{
            "assets/minecraft/optifine/random/entity/",
            "assets/minecraft/mcpatcher/mob/"
        };
        for (int b = 0; b < bases.length; b++) {
            String base = bases[b];
            List<String> files = PackResourceReader.listFiles(base, ".png");
            for (int i = 0; i < files.size(); i++) {
                String full = files.get(i);
                String rel = full.substring(base.length());
                if (!rel.endsWith(".png")) {
                    continue;
                }
                String noExt = rel.substring(0, rel.length() - 4);
                int idx = noExt.length();
                while (idx > 0 && Character.isDigit(noExt.charAt(idx - 1))) {
                    idx--;
                }
                if (idx == noExt.length() || idx == 0) {
                    continue;
                }
                String key = "textures/entity/" + noExt.substring(0, idx) + ".png";
                List<String> list = VARIANTS.get(key);
                if (list == null) {
                    list = new ArrayList<String>();
                    list.add(key);
                    VARIANTS.put(key, list);
                }
                list.add(PackResourceReader.toResourcePath(full));
            }
            Map<String, Properties> props = PackResourceReader.readAllProperties(base);
            for (Map.Entry<String, Properties> e : props.entrySet()) {
                String rel = e.getKey().substring(base.length());
                if (!rel.endsWith(".properties")) {
                    continue;
                }
                String key = "textures/entity/" + rel.substring(0, rel.length() - 11) + ".png";
                String skins = e.getValue().getProperty("skins.1");
                if (skins != null) {
                    String[] parts = skins.trim().split("\\s+");
                    List<String> list = VARIANTS.get(key);
                    if (list != null && parts.length > 0) {
                        List<String> filtered = new ArrayList<String>();
                        String prefix = key.substring(0, key.length() - 4);
                        for (int k = 0; k < parts.length; k++) {
                            if ("1".equals(parts[k])) {
                                filtered.add(key);
                            } else {
                                String candidate = PackResourceReader.toResourcePath(base + prefix.substring("textures/entity/".length()) + parts[k] + ".png");
                                if (list.contains(candidate)) {
                                    filtered.add(candidate);
                                }
                            }
                        }
                        if (!filtered.isEmpty()) {
                            VARIANTS.put(key, filtered);
                        }
                    }
                }
            }
        }
        OptimizerDebug.log("RandomEntities reloaded keys=" + VARIANTS.size());
    }

    public static void setCurrentEntityHash(int hash) {
        CURRENT_ENTITY_HASH.set(Integer.valueOf(hash));
    }

    public static void clearCurrentEntity() {
        CURRENT_ENTITY_HASH.remove();
    }

    public static String resolveEntityTexture(String vanillaPath) {
        if (!OptimizerConfig.get().randomEntities || vanillaPath == null) {
            return null;
        }
        Integer hashObj = CURRENT_ENTITY_HASH.get();
        if (hashObj == null) {
            return null;
        }
        List<String> list;
        synchronized (RandomEntitiesManager.class) {
            if (VARIANTS.isEmpty()) {
                return null;
            }
            list = VARIANTS.get(vanillaPath);
        }
        if (list == null || list.size() <= 1) {
            return null;
        }
        int idx = (hashObj.intValue() & 0x7FFFFFFF) % list.size();
        String chosen = list.get(idx);
        return chosen.equals(vanillaPath) ? null : chosen;
    }
}