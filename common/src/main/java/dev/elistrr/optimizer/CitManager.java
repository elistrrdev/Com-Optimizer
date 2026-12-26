package dev.elistrr.optimizer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

public final class CitManager {
    private static final class CitRule {
        String[] items;
        String texture;
        String displayName;
        int minDamage = -1;
        int maxDamage = -1;
    }

    private static final Map<String, List<CitRule>> BY_ITEM = new HashMap<String, List<CitRule>>();

    private CitManager() {
    }

    public static synchronized void reload() {
        BY_ITEM.clear();
        Map<String, Properties> all = PackResourceReader.readAllProperties(
            "assets/minecraft/optifine/cit/",
            "assets/minecraft/mcpatcher/cit/"
        );
        for (Map.Entry<String, Properties> e : all.entrySet()) {
            Properties p = e.getValue();
            String type = p.getProperty("type", "item").trim().toLowerCase();
            if (!"item".equals(type)) {
                continue;
            }
            String items = p.getProperty("items");
            if (items == null) {
                items = p.getProperty("matchItems");
            }
            String tex = p.getProperty("texture");
            if (items == null || tex == null) {
                continue;
            }
            CitRule r = new CitRule();
            r.items = items.trim().toLowerCase().split("\\s+");
            tex = tex.trim().replace('\\', '/');
            if (!tex.endsWith(".png")) {
                tex += ".png";
            }
            if (tex.startsWith("./")) {
                String dir = e.getKey().substring(0, e.getKey().lastIndexOf('/') + 1);
                tex = PackResourceReader.toResourcePath(dir + tex.substring(2));
            } else if (!tex.contains("/")) {
                String dir = e.getKey().substring(0, e.getKey().lastIndexOf('/') + 1);
                tex = PackResourceReader.toResourcePath(dir + tex);
            }
            r.texture = tex;
            String nbtName = p.getProperty("nbt.display.Name");
            if (nbtName != null && !nbtName.trim().isEmpty()) {
                r.displayName = nbtName.trim();
            }
            String dmg = p.getProperty("damage");
            if (dmg != null && !dmg.trim().isEmpty()) {
                int dash = dmg.indexOf('-');
                try {
                    if (dash > 0) {
                        r.minDamage = Integer.parseInt(dmg.substring(0, dash).trim());
                        r.maxDamage = Integer.parseInt(dmg.substring(dash + 1).trim());
                    } else {
                        int d = Integer.parseInt(dmg.trim());
                        r.minDamage = d;
                        r.maxDamage = d;
                    }
                } catch (NumberFormatException ignored) {
                }
            }
            for (int i = 0; i < r.items.length; i++) {
                String k = r.items[i].replace("minecraft:", "");
                List<CitRule> list = BY_ITEM.get(k);
                if (list == null) {
                    list = new ArrayList<CitRule>();
                    BY_ITEM.put(k, list);
                }
                list.add(r);
            }
        }
        OptimizerDebug.log("CIT reloaded itemRules=" + BY_ITEM.size());
    }

    public static synchronized boolean hasRules() {
        return OptimizerConfig.get().customItems && !BY_ITEM.isEmpty();
    }

    public static String resolveItemTexture(String itemName, String displayName, int damage) {
        if (!OptimizerConfig.get().customItems || itemName == null) {
            return null;
        }
        String key = itemName.toLowerCase().replace("minecraft:", "").replace("item.", "").replace("tile.", "");
        List<CitRule> list;
        synchronized (CitManager.class) {
            list = BY_ITEM.get(key);
        }
        if (list == null || list.isEmpty()) {
            return null;
        }
        for (int i = 0; i < list.size(); i++) {
            CitRule r = list.get(i);
            if (r.minDamage >= 0 && (damage < r.minDamage || damage > r.maxDamage)) {
                continue;
            }
            if (r.displayName != null) {
                if (displayName == null) {
                    continue;
                }
                String pat = r.displayName;
                if (pat.startsWith("ipattern:")) {
                    if (!wildcardMatch(displayName.toLowerCase(), pat.substring(9).toLowerCase())) {
                        continue;
                    }
                } else if (!displayName.equalsIgnoreCase(pat)) {
                    continue;
                }
            }
            return r.texture;
        }
        return null;
    }

    private static boolean wildcardMatch(String text, String pattern) {
        int ti = 0;
        int pi = 0;
        int star = -1;
        int match = 0;
        while (ti < text.length()) {
            if (pi < pattern.length() && (pattern.charAt(pi) == '?' || pattern.charAt(pi) == text.charAt(ti))) {
                ti++;
                pi++;
            } else if (pi < pattern.length() && pattern.charAt(pi) == '*') {
                star = pi++;
                match = ti;
            } else if (star != -1) {
                pi = star + 1;
                ti = ++match;
            } else {
                return false;
            }
        }
        while (pi < pattern.length() && pattern.charAt(pi) == '*') {
            pi++;
        }
        return pi == pattern.length();
    }
}