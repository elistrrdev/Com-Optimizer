package dev.elistrr.optimizer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Pattern;

public final class CitManager {
    public static final class Rule {
        String path;
        int weight;
        List<String> items = new ArrayList<String>();
        String texture;
        final Map<String, String> alternates = new HashMap<String, String>();
        int[][] damage;
        boolean damagePercent;
        int damageMask = -1;
        int[][] stackSize;
        List<Object> enchantments;
        int[][] levels;
        final List<Object[]> nbt = new ArrayList<Object[]>();

        public String textureFor(String original) {
            String key = original.substring(original.lastIndexOf('/') + 1);
            String t = alternates.get(key);
            return t != null ? t : texture;
        }

        public String alternate(String key) {
            return alternates.get(key);
        }
    }

    private static final String[] ENCHANTMENT_NAMES = {
        "protection", "fire_protection", "feather_falling", "blast_protection", "projectile_protection", "respiration",
        "aqua_affinity", "thorns", "depth_strider", null, null, null, null, null, null, null, "sharpness", "smite",
        "bane_of_arthropods", "knockback", "fire_aspect", "looting"
    };

    private static volatile Map<String, List<Rule>> byItem = Collections.emptyMap();
    private static volatile boolean bound;

    private CitManager() {
    }

    public static synchronized Set<String> prepare() {
        bound = false;
        byItem = Collections.emptyMap();
        Set<String> names = new LinkedHashSet<String>();
        if (!OptimizerConfig.get().customItems) {
            return names;
        }
        Map<String, Properties> all = PackResourceReader.readAllProperties("assets/minecraft/optifine/cit/", "assets/minecraft/mcpatcher/cit/");
        if (all.isEmpty()) {
            return names;
        }
        Map<String, int[]> sizes = PackResourceReader.imageSizes("assets/minecraft/optifine/", "assets/minecraft/mcpatcher/");
        Map<String, List<Rule>> next = new HashMap<String, List<Rule>>();
        int skipped = 0;
        for (Map.Entry<String, Properties> e : all.entrySet()) {
            try {
                Rule r = parse(PackResourceReader.toResourcePath(e.getKey()), e.getValue(), sizes);
                if (r == null) {
                    skipped++;
                    continue;
                }
                for (String item : r.items) {
                    List<Rule> list = next.get(item);
                    if (list == null) {
                        list = new ArrayList<Rule>();
                        next.put(item, list);
                    }
                    list.add(r);
                }
                if (r.texture != null) {
                    names.add(r.texture);
                }
                names.addAll(r.alternates.values());
            } catch (Throwable ex) {
                skipped++;
                OptimizerDebug.log("CIT rule error " + e.getKey() + ": " + ex);
            }
        }
        for (List<Rule> list : next.values()) {
            Collections.sort(list, new Comparator<Rule>() {
                @Override
                public int compare(Rule a, Rule b) {
                    return a.weight != b.weight ? Integer.compare(b.weight, a.weight) : a.path.compareTo(b.path);
                }
            });
        }
        byItem = next;
        OptimizerDebug.log("CIT prepared items=" + next.size() + " textures=" + names.size() + " skippedRules=" + skipped);
        return names;
    }

    public static void bind() {
        bound = true;
    }

    public static boolean active() {
        return bound && OptimizerConfig.get().customItems && !byItem.isEmpty();
    }

    public static boolean mayMatch(String name, int id) {
        Map<String, List<Rule>> map = byItem;
        return map.containsKey(name) || map.containsKey(String.valueOf(id));
    }

    public static Rule find(ItemView item) {
        Map<String, List<Rule>> map = byItem;
        Rule a = first(map.get(item.name()), item);
        return a != null ? a : first(map.get(String.valueOf(item.id())), item);
    }

    private static Rule first(List<Rule> list, ItemView item) {
        if (list != null) {
            for (int i = 0; i < list.size(); i++) {
                if (matches(list.get(i), item)) {
                    return list.get(i);
                }
            }
        }
        return null;
    }

    private static boolean matches(Rule r, ItemView item) {
        if (r.damage != null) {
            int d = r.damageMask == -1 ? item.damage() : item.damage() & r.damageMask;
            if (r.damagePercent) {
                d = item.maxDamage() <= 0 ? 0 : (int) (100L * d / item.maxDamage());
            }
            if (!inside(r.damage, d)) {
                return false;
            }
        }
        if (r.stackSize != null && !inside(r.stackSize, item.count())) {
            return false;
        }
        if (r.enchantments != null || r.levels != null) {
            boolean any = false;
            for (int[] e : item.enchantments()) {
                boolean idOk = r.enchantments == null;
                if (!idOk) {
                    for (Object o : r.enchantments) {
                        idOk |= e[0] >= ((int[]) o)[0] && e[0] <= ((int[]) o)[1];
                    }
                }
                any |= idOk && (r.levels == null || inside(r.levels, e[1]));
            }
            if (!any) {
                return false;
            }
        }
        for (Object[] n : r.nbt) {
            boolean any = false;
            for (String v : item.nbt((String[]) n[0])) {
                any |= textMatches(v, n[1]);
            }
            if (!any) {
                return false;
            }
        }
        return true;
    }

    private static boolean textMatches(String value, Object matcher) {
        if (matcher instanceof Pattern) {
            Pattern p = (Pattern) matcher;
            return p.matcher(value).matches() || p.matcher(plain(value)).matches();
        }
        return matcher.equals(value) || matcher.equals(plain(value));
    }

    private static String plain(String s) {
        return s.replaceAll("\u00a7.", "");
    }

    private static boolean inside(int[][] ranges, int v) {
        for (int[] r : ranges) {
            if (v >= r[0] && v <= r[1]) {
                return true;
            }
        }
        return false;
    }

    private static Rule parse(String path, Properties p, Map<String, int[]> sizes) {
        String type = p.getProperty("type", "item").trim().toLowerCase();
        if (!"item".equals(type)) {
            OptimizerDebug.log("CIT type not supported: " + type + " in " + path);
            return null;
        }
        Rule r = new Rule();
        r.path = path;
        r.weight = number(p.getProperty("weight"), 0);
        String dir = path.substring(0, path.lastIndexOf('/') + 1);
        String base = path.substring(dir.length(), path.length() - ".properties".length());
        String items = p.getProperty("items", p.getProperty("matchItems", "")).trim().toLowerCase();
        if (items.isEmpty()) {
            items = base.toLowerCase();
        }
        for (String s : items.split("\\s+")) {
            if (s.matches("\\d+-\\d+")) {
                for (int i : CtmManager.range(s)) {
                    r.items.add(String.valueOf(i));
                }
            } else {
                r.items.add(s.startsWith("minecraft:") ? s.substring(10) : s);
            }
        }
        String root = AtlasTiles.rootOf(path);
        String texture = p.getProperty("texture", p.getProperty("tile"));
        if (texture == null && p.getProperty("model") == null) {
            texture = base;
        }
        r.texture = texture == null ? null : usable(AtlasTiles.tileName(texture, dir, root), sizes);
        for (String key : p.stringPropertyNames()) {
            String v = p.getProperty(key).trim();
            if (key.startsWith("texture.")) {
                String t = usable(AtlasTiles.tileName(v, dir, root), sizes);
                if (t != null) {
                    r.alternates.put(key.substring(8).trim(), t);
                }
            } else if (key.startsWith("nbt.")) {
                r.nbt.add(new Object[]{key.substring(4).split("\\."), matcher(v)});
            }
        }
        if (r.texture == null && r.alternates.isEmpty()) {
            return null;
        }
        String damage = p.getProperty("damage");
        if (damage != null) {
            r.damagePercent = damage.indexOf('%') >= 0;
            r.damage = ranges(damage.replace("%", ""));
        }
        r.damageMask = number(p.getProperty("damageMask"), -1);
        r.stackSize = ranges(p.getProperty("stackSize"));
        r.levels = ranges(p.getProperty("enchantmentLevels"));
        String ench = p.getProperty("enchantmentIDs", p.getProperty("enchantments"));
        if (ench != null) {
            r.enchantments = new ArrayList<Object>();
            for (String s : ench.trim().toLowerCase().split("\\s+")) {
                int id = enchantment(s.startsWith("minecraft:") ? s.substring(10) : s);
                if (id >= 0) {
                    r.enchantments.add(new int[]{id, id});
                } else if (s.matches("\\d+(-\\d+)?")) {
                    int[][] one = ranges(s);
                    r.enchantments.add(one[0]);
                }
            }
        }
        return r;
    }

    private static int enchantment(String name) {
        for (int i = 0; i < ENCHANTMENT_NAMES.length; i++) {
            if (name.equals(ENCHANTMENT_NAMES[i])) {
                return i;
            }
        }
        String[] tools = {"efficiency", "silk_touch", "unbreaking", "fortune"};
        for (int i = 0; i < tools.length; i++) {
            if (name.equals(tools[i])) return 32 + i;
        }
        String[] bow = {"power", "punch", "flame", "infinity"};
        for (int i = 0; i < bow.length; i++) {
            if (name.equals(bow[i])) return 48 + i;
        }
        return name.equals("luck_of_the_sea") ? 61 : name.equals("lure") ? 62 : -1;
    }

    private static String usable(String name, Map<String, int[]> sizes) {
        if (!AtlasTiles.isExtra(name)) {
            return name.startsWith("items/") ? name : null;
        }
        return AtlasTiles.usable(sizes.get("assets/minecraft/" + name + ".png")) ? name : null;
    }

    private static Object matcher(String v) {
        if (v.startsWith("pattern:")) {
            return wildcard(v.substring(8), 0);
        }
        if (v.startsWith("ipattern:")) {
            return wildcard(v.substring(9), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
        }
        if (v.startsWith("regex:")) {
            return Pattern.compile(v.substring(6));
        }
        if (v.startsWith("iregex:")) {
            return Pattern.compile(v.substring(7), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
        }
        return v;
    }

    private static Pattern wildcard(String s, int flags) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            sb.append(c == '*' ? ".*" : c == '?' ? "." : Pattern.quote(String.valueOf(c)));
        }
        return Pattern.compile(sb.toString(), flags | Pattern.DOTALL);
    }

    private static int[][] ranges(String spec) {
        if (spec == null || spec.trim().isEmpty()) {
            return null;
        }
        String[] parts = spec.trim().split("\\s+");
        int[][] out = new int[parts.length][];
        for (int i = 0; i < parts.length; i++) {
            int dash = parts[i].indexOf('-');
            if (dash < 0) {
                int v = Integer.parseInt(parts[i]);
                out[i] = new int[]{v, v};
            } else {
                String b = parts[i].substring(dash + 1);
                out[i] = new int[]{dash == 0 ? 0 : Integer.parseInt(parts[i].substring(0, dash)), b.isEmpty() ? Integer.MAX_VALUE : Integer.parseInt(b)};
            }
        }
        return out;
    }

    private static int number(String s, int def) {
        try {
            return s == null ? def : Integer.decode(s.trim()).intValue();
        } catch (NumberFormatException ex) {
            return def;
        }
    }
}