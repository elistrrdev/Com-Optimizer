package dev.elistrr.optimizer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

public final class CustomGuisManager {
    private static final class GuiRule {
        String container;
        String texture;
        String name;
        String[] biomes;
        int minY = Integer.MIN_VALUE;
        int maxY = Integer.MAX_VALUE;
    }

    private static final Map<String, List<GuiRule>> RULES = new HashMap<String, List<GuiRule>>();

    private CustomGuisManager() {
    }

    public static synchronized void reload() {
        RULES.clear();
        Map<String, Properties> all = PackResourceReader.readAllProperties(
            "assets/minecraft/optifine/gui/container/",
            "assets/minecraft/mcpatcher/gui/container/"
        );
        for (Map.Entry<String, Properties> e : all.entrySet()) {
            Properties p = e.getValue();
            String container = p.getProperty("container");
            String texture = p.getProperty("texture");
            if (container == null || texture == null) {
                continue;
            }
            GuiRule rule = new GuiRule();
            rule.container = container.trim().toLowerCase();
            String tex = texture.trim().replace('\\', '/');
            if (!tex.endsWith(".png")) {
                tex += ".png";
            }
            if (tex.startsWith("./")) {
                String dir = e.getKey().substring(0, e.getKey().lastIndexOf('/') + 1);
                tex = PackResourceReader.toResourcePath(dir + tex.substring(2));
            } else if (!tex.startsWith("textures/") && !tex.startsWith("optifine/") && !tex.startsWith("mcpatcher/")) {
                tex = "textures/gui/" + tex;
            }
            rule.texture = tex;
            String n = p.getProperty("name");
            if (n != null && !n.trim().isEmpty()) {
                rule.name = n.trim();
            }
            String biomes = p.getProperty("biomes");
            if (biomes != null && !biomes.trim().isEmpty()) {
                rule.biomes = biomes.trim().toLowerCase().split("[\\s,]+");
            }
            String heights = p.getProperty("heights");
            if (heights != null && !heights.trim().isEmpty()) {
                int dash = heights.indexOf('-');
                try {
                    if (dash > 0) {
                        rule.minY = Integer.parseInt(heights.substring(0, dash).replace("(", "").replace(")", "").trim());
                        rule.maxY = Integer.parseInt(heights.substring(dash + 1).replace("(", "").replace(")", "").trim());
                    }
                } catch (NumberFormatException ignored) {
                }
            }
            List<GuiRule> list = RULES.get(rule.container);
            if (list == null) {
                list = new ArrayList<GuiRule>();
                RULES.put(rule.container, list);
            }
            list.add(rule);
        }
        OptimizerDebug.log("CustomGuis reloaded containers=" + RULES.size());
    }

    public static synchronized boolean hasRules() {
        return OptimizerConfig.get().customGuis && !RULES.isEmpty();
    }

    public static String resolveTexture(String vanillaPath, String biomeName, int y) {
        if (!OptimizerConfig.get().customGuis || vanillaPath == null) {
            return null;
        }
        String container = mapContainer(vanillaPath);
        if (container == null) {
            return null;
        }
        List<GuiRule> list;
        synchronized (CustomGuisManager.class) {
            list = RULES.get(container);
            if (list == null || list.isEmpty()) {
                return null;
            }
            String lb = biomeName == null ? "" : biomeName.toLowerCase();
            for (int i = 0; i < list.size(); i++) {
                GuiRule r = list.get(i);
                if (y < r.minY || y > r.maxY) {
                    continue;
                }
                if (r.biomes != null && !matchBiome(r.biomes, lb)) {
                    continue;
                }
                return r.texture;
            }
        }
        return null;
    }

    private static boolean matchBiome(String[] allowed, String biome) {
        if (biome.isEmpty()) {
            return false;
        }
        for (int i = 0; i < allowed.length; i++) {
            String a = allowed[i].replace("_", "");
            String b = biome.replace(" ", "").replace("_", "");
            if (a.equals(b)) {
                return true;
            }
        }
        return false;
    }

    private static String mapContainer(String path) {
        String p = path.toLowerCase();
        if (!p.contains("gui/container/")) {
            return null;
        }
        if (p.contains("generic_54")) return "chest";
        if (p.contains("crafting_table")) return "crafting";
        if (p.contains("furnace")) return "furnace";
        if (p.contains("anvil")) return "anvil";
        if (p.contains("beacon")) return "beacon";
        if (p.contains("brewing_stand")) return "brewing_stand";
        if (p.contains("dispenser")) return "dispenser";
        if (p.contains("enchanting_table")) return "enchantment";
        if (p.contains("hopper")) return "hopper";
        if (p.contains("horse")) return "horse";
        if (p.contains("villager")) return "villager";
        if (p.contains("inventory")) return "inventory";
        return null;
    }
}