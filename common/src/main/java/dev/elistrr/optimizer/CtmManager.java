package dev.elistrr.optimizer;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import javax.imageio.ImageIO;

public final class CtmManager {
    private static final int CONNECT_BLOCK = 0;
    private static final int CONNECT_STATE = 1;
    private static final int CONNECT_MATERIAL = 2;

    private static final class BlockMatch {
        String name;
        int id = -1;
        int metaMask = -1;
        List<String[]> properties;
    }

    private static final class Rule {
        String path;
        String method;
        String[] tiles;
        Object[] sprites;
        int width = 1;
        int height = 1;
        int[] weights;
        int faces = 63;
        int metaMask = -1;
        int minY = Integer.MIN_VALUE;
        int maxY = Integer.MAX_VALUE;
        Set<String> biomes;
        boolean biomesInverted;
        int connect;
        boolean innerSeams;
        int symmetry = 1;
        List<BlockMatch> blocks;
        Set<String> matchTiles;
    }

    private static final class Rules {
        final Map<String, List<Rule>> byTile = new HashMap<String, List<Rule>>();
        final List<Rule> byBlock = new ArrayList<Rule>();
        final Set<String> names = new LinkedHashSet<String>();
        final ConcurrentHashMap<Object, Rule[]> blockCache = new ConcurrentHashMap<Object, Rule[]>();
        volatile boolean bound;
    }

    private static final int[] CTM_INDEX = {
        0, 3, 0, 3, 12, 5, 12, 15, 0, 3, 0, 3, 12, 5, 12, 15,
        1, 2, 1, 2, 4, 7, 4, 29, 1, 2, 1, 2, 13, 31, 13, 14,
        0, 3, 0, 3, 12, 5, 12, 15, 0, 3, 0, 3, 12, 5, 12, 15,
        1, 2, 1, 2, 4, 7, 4, 29, 1, 2, 1, 2, 13, 31, 13, 14,
        36, 17, 36, 17, 24, 19, 24, 43, 36, 17, 36, 17, 24, 19, 24, 43,
        16, 18, 16, 18, 6, 46, 6, 21, 16, 18, 16, 18, 28, 9, 28, 22,
        36, 17, 36, 17, 24, 19, 24, 43, 36, 17, 36, 17, 24, 19, 24, 43,
        37, 40, 37, 40, 30, 8, 30, 34, 37, 40, 37, 40, 25, 23, 25, 45,
        0, 3, 0, 3, 12, 5, 12, 15, 0, 3, 0, 3, 12, 5, 12, 15,
        1, 2, 1, 2, 4, 7, 4, 29, 1, 2, 1, 2, 13, 31, 13, 14,
        0, 3, 0, 3, 12, 5, 12, 15, 0, 3, 0, 3, 12, 5, 12, 15,
        1, 2, 1, 2, 4, 7, 4, 29, 1, 2, 1, 2, 13, 31, 13, 14,
        36, 39, 36, 39, 24, 41, 24, 27, 36, 39, 36, 39, 24, 41, 24, 27,
        16, 42, 16, 42, 6, 20, 6, 10, 16, 42, 16, 42, 28, 35, 28, 44,
        36, 39, 36, 39, 24, 41, 24, 27, 36, 39, 36, 39, 24, 41, 24, 27,
        37, 38, 37, 38, 30, 11, 30, 32, 37, 38, 37, 38, 25, 33, 25, 26
    };

    private static final int[] LINE_INDEX = {3, 2, 0, 1};
    private static final int LEFT = 1;
    private static final int DOWN_LEFT = 2;
    private static final int DOWN = 4;
    private static final int DOWN_RIGHT = 8;
    private static final int RIGHT = 16;
    private static final int UP_RIGHT = 32;
    private static final int UP = 64;
    private static final int UP_LEFT = 128;

    private static final String[] GLASS = {
        "glass", "glass_white", "glass_orange", "glass_magenta", "glass_light_blue", "glass_yellow", "glass_lime",
        "glass_pink", "glass_gray", "glass_silver", "glass_cyan", "glass_purple", "glass_blue", "glass_brown",
        "glass_green", "glass_red", "glass_black"
    };

    private static volatile Rules rules = new Rules();
    private static final Map<String, BufferedImage> BASE_IMAGES = new HashMap<String, BufferedImage>();

    private CtmManager() {
    }

    public static synchronized Set<String> prepare() {
        Rules next = new Rules();
        rules = next;
        BASE_IMAGES.clear();
        if (OptimizerConfig.get().connectedTextures == 0) {
            return next.names;
        }
        String[] dirs = {"assets/minecraft/optifine/ctm/", "assets/minecraft/mcpatcher/ctm/"};
        Map<String, Properties> all = PackResourceReader.readAllProperties(dirs);
        Map<String, int[]> sizes = all.isEmpty() ? Collections.<String, int[]>emptyMap() : PackResourceReader.imageSizes("assets/minecraft/optifine/", "assets/minecraft/mcpatcher/");
        int skipped = 0;
        for (Map.Entry<String, Properties> e : all.entrySet()) {
            try {
                Rule r = parse(PackResourceReader.toResourcePath(e.getKey()), e.getValue(), sizes);
                if (r == null) {
                    skipped++;
                    continue;
                }
                add(next, r);
            } catch (Throwable ex) {
                skipped++;
                OptimizerDebug.log("CTM rule error " + e.getKey() + ": " + ex);
            }
        }
        int fromPacks = next.names.size();
        addDefaultGlass(next);
        OptimizerDebug.log("CTM prepared packTiles=" + fromPacks + " allTiles=" + next.names.size() + " skippedRules=" + skipped);
        return next.names;
    }

    private static void add(Rules target, Rule r) {
        if (r.matchTiles != null) {
            for (String t : r.matchTiles) {
                List<Rule> list = target.byTile.get(t);
                if (list == null) {
                    list = new ArrayList<Rule>();
                    target.byTile.put(t, list);
                }
                list.add(r);
            }
        } else {
            target.byBlock.add(r);
        }
        for (String t : r.tiles) {
            if (AtlasTiles.isExtra(t)) {
                target.names.add(t);
            }
        }
    }

    private static void addDefaultGlass(Rules target) {
        for (String glass : GLASS) {
            if (target.byTile.containsKey(glass) || PackResourceReader.exists("textures/blocks/" + glass + ".png")) {
                continue;
            }
            BufferedImage base = readGameImage("textures/blocks/" + glass + ".png");
            if (base == null || base.getWidth() != 16 || base.getHeight() != 16) {
                continue;
            }
            BASE_IMAGES.put(glass, base);
            Rule r = new Rule();
            r.path = AtlasTiles.GENERATED + glass;
            r.method = "ctm";
            r.connect = CONNECT_STATE;
            r.matchTiles = Collections.singleton(glass);
            r.tiles = new String[47];
            for (int i = 0; i < 47; i++) {
                r.tiles[i] = AtlasTiles.GENERATED + i + "/" + glass;
            }
            add(target, r);
        }
    }

    private static BufferedImage readGameImage(String path) {
        InputStream in = null;
        try {
            in = CtmManager.class.getResourceAsStream("/assets/minecraft/" + path);
            return in == null ? null : ImageIO.read(in);
        } catch (Throwable ex) {
            return null;
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    public static synchronized BufferedImage generatedImage(String path) {
        if (!AtlasTiles.isGenerated(path)) {
            return null;
        }
        String rest = path.substring(AtlasTiles.GENERATED.length());
        if (rest.endsWith(".png")) {
            rest = rest.substring(0, rest.length() - 4);
        }
        int slash = rest.indexOf('/');
        if (slash < 0) {
            return null;
        }
        BufferedImage base = BASE_IMAGES.get(rest.substring(slash + 1));
        if (base == null) {
            return null;
        }
        int index = Integer.parseInt(rest.substring(0, slash));
        int bits = 0;
        for (int i = CTM_INDEX.length - 1; i >= 0; i--) {
            if (CTM_INDEX[i] == index) {
                bits = i;
            }
        }
        return connectedGlass(base, bits);
    }

    private static int innerColor(BufferedImage base) {
        Map<Integer, Integer> counts = new HashMap<Integer, Integer>();
        int best = 0;
        int most = 0;
        for (int y = 1; y < base.getHeight() - 1; y++) {
            for (int x = 1; x < base.getWidth() - 1; x++) {
                Integer c = Integer.valueOf(base.getRGB(x, y));
                Integer old = counts.get(c);
                int now = old == null ? 1 : old.intValue() + 1;
                counts.put(c, Integer.valueOf(now));
                if (now > most) {
                    most = now;
                    best = c.intValue();
                }
            }
        }
        return best;
    }

    private static BufferedImage connectedGlass(BufferedImage base, int bits) {
        int n = base.getWidth();
        int last = n - 1;
        BufferedImage out = new BufferedImage(n, n, BufferedImage.TYPE_INT_ARGB);
        int fill = innerColor(base);
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                int c = base.getRGB(x, y);
                boolean left = x == 0;
                boolean right = x == last;
                boolean top = y == 0;
                boolean bottom = y == last;
                if (left || right || top || bottom) {
                    boolean keep = left && (bits & LEFT) == 0 || right && (bits & RIGHT) == 0
                        || top && (bits & UP) == 0 || bottom && (bits & DOWN) == 0
                        || left && top && (bits & UP_LEFT) == 0 || right && top && (bits & UP_RIGHT) == 0
                        || left && bottom && (bits & DOWN_LEFT) == 0 || right && bottom && (bits & DOWN_RIGHT) == 0;
                    if (!keep) {
                        c = fill;
                    }
                }
                out.setRGB(x, y, c);
            }
        }
        return out;
    }

    public interface SpriteLookup {
        Object find(String name);
    }

    public static void bind(SpriteLookup lookup) {
        Rules r = rules;
        Set<Rule> all = new HashSet<Rule>(r.byBlock);
        for (List<Rule> list : r.byTile.values()) {
            all.addAll(list);
        }
        for (Rule rule : all) {
            Object[] sprites = new Object[rule.tiles.length];
            for (int i = 0; i < sprites.length; i++) {
                sprites[i] = lookup.find(rule.tiles[i]);
            }
            rule.sprites = sprites;
        }
        r.bound = true;
    }

    public static boolean active() {
        Rules r = rules;
        return r.bound && OptimizerConfig.get().connectedTextures > 0 && (!r.byTile.isEmpty() || !r.byBlock.isEmpty());
    }

    public static Object resolve(String tile, BlockView view, int x, int y, int z, int face, int[] right, int[] down) {
        Rules r = rules;
        List<Rule> list = r.byTile.get(tile);
        if (list != null) {
            for (int i = 0; i < list.size(); i++) {
                Object s = apply(list.get(i), view, x, y, z, face, right, down);
                if (s != null) {
                    return s;
                }
            }
        }
        if (r.byBlock.isEmpty()) {
            return null;
        }
        Object block = view.block(x, y, z);
        if (block == null) {
            return null;
        }
        Rule[] forBlock = r.blockCache.get(block);
        if (forBlock == null) {
            forBlock = rulesFor(r, view, block);
            r.blockCache.put(block, forBlock);
        }
        for (Rule rule : forBlock) {
            if (!matchesState(rule, view, block, x, y, z)) {
                continue;
            }
            Object s = apply(rule, view, x, y, z, face, right, down);
            if (s != null) {
                return s;
            }
        }
        return null;
    }

    private static Rule[] rulesFor(Rules r, BlockView view, Object block) {
        String name = view.blockName(block);
        int id = view.blockId(block);
        List<Rule> out = new ArrayList<Rule>();
        for (Rule rule : r.byBlock) {
            for (BlockMatch m : rule.blocks) {
                if (m.id >= 0 ? m.id == id : m.name.equals(name)) {
                    out.add(rule);
                    break;
                }
            }
        }
        return out.toArray(new Rule[0]);
    }

    private static boolean matchesState(Rule rule, BlockView view, Object block, int x, int y, int z) {
        String name = view.blockName(block);
        int id = view.blockId(block);
        for (BlockMatch m : rule.blocks) {
            if (m.id >= 0 ? m.id != id : !m.name.equals(name)) {
                continue;
            }
            if (m.metaMask != -1 && (m.metaMask & 1 << view.meta(x, y, z)) == 0) {
                continue;
            }
            if (m.properties == null) {
                return true;
            }
            String text = view.stateText(x, y, z);
            if (text == null) {
                continue;
            }
            boolean all = true;
            String padded = "," + text.substring(text.indexOf('[') + 1).replace(']', ',');
            for (String[] p : m.properties) {
                boolean any = false;
                for (int i = 1; i < p.length; i++) {
                    any |= padded.contains("," + p[0] + "=" + p[i] + ",");
                }
                all &= any;
            }
            if (all) {
                return true;
            }
        }
        return false;
    }

    private static Object apply(Rule r, BlockView view, int x, int y, int z, int face, int[] right, int[] down) {
        if ((r.faces & 1 << face) == 0 || y < r.minY || y > r.maxY) {
            return null;
        }
        if (r.metaMask != -1 && (r.metaMask & 1 << view.meta(x, y, z)) == 0) {
            return null;
        }
        if (r.biomes != null) {
            String biome = view.biome(x, y, z);
            if (r.biomes.contains(normalizeBiome(biome)) == r.biomesInverted) {
                return null;
            }
        }
        int index = index(r, view, x, y, z, face, right, down);
        return index < 0 || r.sprites == null || index >= r.sprites.length ? null : r.sprites[index];
    }

    private static int index(Rule r, BlockView view, int x, int y, int z, int face, int[] right, int[] down) {
        String m = r.method;
        if ("fixed".equals(m)) {
            return 0;
        }
        if ("random".equals(m)) {
            int side = r.symmetry == 6 ? 0 : r.symmetry == 2 ? face / 2 : face;
            int h = hash(x, y, z, side);
            if (r.weights == null) {
                return h % r.tiles.length;
            }
            int sum = 0;
            for (int w : r.weights) {
                sum += w;
            }
            int pick = sum <= 0 ? 0 : h % sum;
            for (int i = 0; i < r.weights.length; i++) {
                pick -= r.weights[i];
                if (pick < 0) {
                    return i;
                }
            }
            return 0;
        }
        if ("repeat".equals(m)) {
            int tx = Math.floorMod(along(right, x, y, z), r.width);
            int ty = Math.floorMod(along(down, x, y, z), r.height);
            return ty * r.width + tx;
        }
        if ("ctm".equals(m)) {
            int bits = 0;
            if (joined(r, view, x, y, z, face, right, -1, down, 0)) bits |= LEFT;
            if (joined(r, view, x, y, z, face, right, 1, down, 0)) bits |= RIGHT;
            if (joined(r, view, x, y, z, face, right, 0, down, 1)) bits |= DOWN;
            if (joined(r, view, x, y, z, face, right, 0, down, -1)) bits |= UP;
            if (OptimizerConfig.get().connectedTextures == 1) {
                bits |= DOWN_LEFT | DOWN_RIGHT | UP_LEFT | UP_RIGHT;
            } else {
                if ((bits & (LEFT | DOWN)) == (LEFT | DOWN) && joined(r, view, x, y, z, face, right, -1, down, 1)) bits |= DOWN_LEFT;
                if ((bits & (RIGHT | DOWN)) == (RIGHT | DOWN) && joined(r, view, x, y, z, face, right, 1, down, 1)) bits |= DOWN_RIGHT;
                if ((bits & (LEFT | UP)) == (LEFT | UP) && joined(r, view, x, y, z, face, right, -1, down, -1)) bits |= UP_LEFT;
                if ((bits & (RIGHT | UP)) == (RIGHT | UP) && joined(r, view, x, y, z, face, right, 1, down, -1)) bits |= UP_RIGHT;
            }
            return CTM_INDEX[bits];
        }
        if (face < 2) {
            return -1;
        }
        if ("top".equals(m)) {
            return joined(r, view, x, y, z, face, right, 0, down, -1) ? 0 : -1;
        }
        boolean verticalFirst = m.startsWith("vertical");
        int first = line(r, view, x, y, z, face, right, down, verticalFirst);
        if (first != 3 || m.indexOf('+') < 0) {
            return first;
        }
        int second = line(r, view, x, y, z, face, right, down, !verticalFirst);
        return second == 3 ? 3 : second + 4;
    }

    private static int line(Rule r, BlockView view, int x, int y, int z, int face, int[] right, int[] down, boolean vertical) {
        boolean a;
        boolean b;
        if (vertical) {
            a = joined(r, view, x, y, z, face, right, 0, down, 1);
            b = joined(r, view, x, y, z, face, right, 0, down, -1);
        } else {
            a = joined(r, view, x, y, z, face, right, -1, down, 0);
            b = joined(r, view, x, y, z, face, right, 1, down, 0);
        }
        return LINE_INDEX[(a ? 1 : 0) | (b ? 2 : 0)];
    }

    private static int along(int[] dir, int x, int y, int z) {
        int v = dir[0] * x + dir[1] * y + dir[2] * z;
        return dir[0] + dir[2] < 0 ? v - 1 : v;
    }

    private static boolean joined(Rule r, BlockView view, int x, int y, int z, int face, int[] right, int rs, int[] down, int ds) {
        int nx = x + right[0] * rs + down[0] * ds;
        int ny = y + right[1] * rs + down[1] * ds;
        int nz = z + right[2] * rs + down[2] * ds;
        boolean same;
        if (r.connect == CONNECT_BLOCK) {
            same = view.block(nx, ny, nz) == view.block(x, y, z);
        } else if (r.connect == CONNECT_MATERIAL) {
            same = view.material(nx, ny, nz) == view.material(x, y, z);
        } else {
            Object s = view.state(nx, ny, nz);
            same = s != null && s.equals(view.state(x, y, z));
        }
        if (!same || !r.innerSeams) {
            return same;
        }
        int fx = face == 4 ? -1 : face == 5 ? 1 : 0;
        int fy = face == 0 ? -1 : face == 1 ? 1 : 0;
        int fz = face == 2 ? -1 : face == 3 ? 1 : 0;
        return !view.opaque(nx + fx, ny + fy, nz + fz);
    }

    static int hash(int x, int y, int z, int f) {
        int h = x * 3129871 ^ z * 116129781 ^ y * 19349663 ^ f * 83492791;
        h = h * h * 42317861 + h * 11;
        return ((h >>> 16) ^ h) & 0x7FFFFFFF;
    }

    private static Rule parse(String path, Properties p, Map<String, int[]> sizes) {
        Rule r = new Rule();
        r.path = path;
        r.method = p.getProperty("method", "ctm").trim().toLowerCase();
        if ("glass".equals(r.method)) r.method = "ctm";
        if ("bookshelf".equals(r.method)) r.method = "horizontal";
        if ("sandstone".equals(r.method)) r.method = "top";
        if ("v+h".equals(r.method)) r.method = "vertical+horizontal";
        if ("h+v".equals(r.method)) r.method = "horizontal+vertical";
        String dir = path.substring(0, path.lastIndexOf('/') + 1);
        String base = path.substring(dir.length(), path.length() - ".properties".length()).toLowerCase();
        r.width = Math.max(1, number(p.getProperty("width"), 1));
        r.height = Math.max(1, number(p.getProperty("height"), 1));
        int needed = "ctm".equals(r.method) ? 47 : r.method.indexOf('+') > 0 ? 7
            : "horizontal".equals(r.method) || "vertical".equals(r.method) ? 4
            : "repeat".equals(r.method) ? r.width * r.height
            : "top".equals(r.method) || "fixed".equals(r.method) || "random".equals(r.method) ? 1 : -1;
        if (needed < 0) {
            OptimizerDebug.log("CTM method not supported: " + r.method + " in " + path);
            return null;
        }
        r.tiles = tiles(p.getProperty("tiles", "ctm".equals(r.method) ? "0-46" : ""), dir, AtlasTiles.rootOf(path));
        if (r.tiles.length < needed) {
            return null;
        }
        boolean any = false;
        for (int i = 0; i < r.tiles.length; i++) {
            if (AtlasTiles.isExtra(r.tiles[i])) {
                if (!AtlasTiles.usable(sizes.get("assets/minecraft/" + r.tiles[i] + ".png"))) {
                    r.tiles[i] = "";
                    continue;
                }
            }
            any |= !r.tiles[i].isEmpty();
        }
        if (!any) {
            return null;
        }
        r.weights = weights(p.getProperty("weights"), r.tiles.length);
        r.faces = faces(p.getProperty("faces"));
        r.metaMask = mask(p.getProperty("metadata"));
        r.minY = number(p.getProperty("minHeight"), r.minY);
        r.maxY = number(p.getProperty("maxHeight"), r.maxY);
        String heights = p.getProperty("heights");
        if (heights != null) {
            String[] h = heights.trim().split("\\s+")[0].split("-");
            r.minY = number(h[0], r.minY);
            r.maxY = h.length > 1 ? number(h[1], r.maxY) : r.minY;
        }
        String biomes = p.getProperty("biomes");
        if (biomes != null && !biomes.trim().isEmpty()) {
            String b = biomes.trim();
            r.biomesInverted = b.startsWith("!");
            r.biomes = new HashSet<String>();
            for (String s : (r.biomesInverted ? b.substring(1) : b).split("\\s+")) {
                r.biomes.add(normalizeBiome(s));
            }
        }
        r.innerSeams = Boolean.parseBoolean(p.getProperty("innerSeams", "false").trim());
        String symmetry = p.getProperty("symmetry", "none").trim().toLowerCase();
        r.symmetry = "all".equals(symmetry) ? 6 : "opposite".equals(symmetry) ? 2 : 1;

        String mt = p.getProperty("matchTiles", "").trim();
        String mb = p.getProperty("matchBlocks", "").trim();
        if (mt.isEmpty() && mb.isEmpty()) {
            if (base.matches("block\\d+.*")) {
                mb = base.substring(5).replaceAll("\\D.*$", "");
            } else {
                mt = base;
            }
        }
        if (!mt.isEmpty()) {
            r.matchTiles = new LinkedHashSet<String>();
            for (String s : mt.split("\\s+")) {
                String t = s.toLowerCase().replace("minecraft:", "");
                if (t.endsWith(".png")) t = t.substring(0, t.length() - 4);
                if (t.startsWith("textures/")) t = t.substring(9);
                if (t.startsWith("blocks/")) t = t.substring(7);
                r.matchTiles.add(t);
            }
            r.connect = CONNECT_STATE;
        } else {
            r.blocks = new ArrayList<BlockMatch>();
            for (String s : mb.split("\\s+")) {
                parseBlock(s.toLowerCase(), r.blocks);
            }
            r.connect = CONNECT_BLOCK;
        }
        String connect = p.getProperty("connect", "").trim().toLowerCase();
        if ("block".equals(connect)) r.connect = CONNECT_BLOCK;
        if ("tile".equals(connect) || "state".equals(connect)) r.connect = CONNECT_STATE;
        if ("material".equals(connect)) r.connect = CONNECT_MATERIAL;
        return r;
    }

    private static void parseBlock(String token, List<BlockMatch> out) {
        String[] parts = token.split(":");
        int at = 0;
        if (parts.length > 1 && parts[0].equals("minecraft")) {
            at = 1;
        }
        String name = parts[at];
        BlockMatch m = new BlockMatch();
        for (int i = at + 1; i < parts.length; i++) {
            int eq = parts[i].indexOf('=');
            if (eq > 0) {
                if (m.properties == null) {
                    m.properties = new ArrayList<String[]>();
                }
                m.properties.add((parts[i].substring(0, eq) + "," + parts[i].substring(eq + 1)).split(","));
            } else {
                m.metaMask = mask(parts[i].replace(',', ' '));
            }
        }
        if (name.matches("\\d+(-\\d+)?")) {
            for (int id : range(name)) {
                BlockMatch c = new BlockMatch();
                c.id = id;
                c.metaMask = m.metaMask;
                c.properties = m.properties;
                out.add(c);
            }
            return;
        }
        m.name = name;
        out.add(m);
    }

    private static String[] tiles(String spec, String dir, String root) {
        List<String> out = new ArrayList<String>();
        for (String s : spec.trim().split("[\\s,]+")) {
            if (s.isEmpty()) {
                continue;
            }
            if (s.startsWith("<")) {
                out.add("");
            } else if (s.matches("\\d+-\\d+")) {
                for (int i : range(s)) {
                    out.add(dir + i);
                }
            } else {
                out.add(AtlasTiles.tileName(s, dir, root));
            }
        }
        return out.toArray(new String[0]);
    }

    static int[] range(String s) {
        String[] ab = s.split("-");
        int a = Integer.parseInt(ab[0]);
        int b = ab.length > 1 ? Integer.parseInt(ab[1]) : a;
        if (b < a || b - a > 4096) {
            return new int[0];
        }
        int[] out = new int[b - a + 1];
        for (int i = 0; i < out.length; i++) {
            out[i] = a + i;
        }
        return out;
    }

    private static int[] weights(String spec, int count) {
        if (spec == null || spec.trim().isEmpty()) {
            return null;
        }
        String[] parts = spec.trim().split("\\s+");
        int[] out = new int[count];
        Arrays.fill(out, 1);
        for (int i = 0; i < count && i < parts.length; i++) {
            out[i] = Math.max(0, number(parts[i], 1));
        }
        return out;
    }

    private static int mask(String spec) {
        if (spec == null || spec.trim().isEmpty()) {
            return -1;
        }
        int mask = 0;
        for (String s : spec.trim().split("\\s+")) {
            if (s.matches("\\d+(-\\d+)?")) {
                for (int i : range(s)) {
                    if (i < 16) {
                        mask |= 1 << i;
                    }
                }
            }
        }
        return mask;
    }

    private static int faces(String spec) {
        if (spec == null || spec.trim().isEmpty()) {
            return 63;
        }
        int mask = 0;
        for (String s : spec.trim().toLowerCase().split("[\\s,]+")) {
            if ("bottom".equals(s) || "down".equals(s)) mask |= 1;
            else if ("top".equals(s) || "up".equals(s)) mask |= 2;
            else if ("north".equals(s)) mask |= 4;
            else if ("south".equals(s)) mask |= 8;
            else if ("west".equals(s)) mask |= 16;
            else if ("east".equals(s)) mask |= 32;
            else if ("sides".equals(s)) mask |= 60;
            else if ("all".equals(s)) mask |= 63;
        }
        return mask;
    }

    private static int number(String s, int def) {
        if (s == null) {
            return def;
        }
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException ex) {
            return def;
        }
    }

    private static String normalizeBiome(String s) {
        return s == null ? "" : s.toLowerCase().replaceAll("[\\s_]", "");
    }
}