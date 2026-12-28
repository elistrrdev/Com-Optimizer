package dev.elistrr.optimizer.v1_7_10;

import dev.elistrr.optimizer.BetterGrass;
import dev.elistrr.optimizer.CtmManager;
import dev.elistrr.optimizer.NaturalTexturesManager;
import dev.elistrr.optimizer.OptimizerConfig;
import dev.elistrr.optimizer.OptimizerDebug;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public final class BlockIcons {
    private static final int[][] RIGHT = {{1, 0, 0}, {1, 0, 0}, {-1, 0, 0}, {1, 0, 0}, {0, 0, 1}, {0, 0, -1}};
    private static final int[][] DOWN = {{0, 0, 1}, {0, 0, 1}, {0, -1, 0}, {0, -1, 0}, {0, -1, 0}, {0, -1, 0}};
    private static final int[] TURN = {0, 1, 3, 2};
    private static final String[] SNOW_CLASSES = {"akz", "ala", "ald", "aoa", "ane", "aoi", "akh", "ako", "alc", "amc", "anj", "anz"};
    private static final Class<?>[] SNOW_TYPES = new Class<?>[SNOW_CLASSES.length];
    private static final Map<Class<?>, Boolean> SNOW_CANDIDATES = new HashMap<Class<?>, Boolean>();

    private static final Field WORLD;
    private static final Field OVERRIDE;
    private static final Field AO;
    private static final Field[] BOUNDS = new Field[6];
    private static final Field[] ROTATE = new Field[6];
    private static final Field[][] COLORS = new Field[3][4];
    private static final Method ICON_NAME;
    private static final Method RENDER_TYPE;
    private static final Method COLOR;
    private static final Method SET_BOUNDS;
    private static final Method RENDER_STANDARD;
    private static final Object TESSELLATOR;
    private static final Method SET_COLOR;
    private static final MethodHandle ADD_VERTEX;
    private static final Object SNOW;

    private static Map<String, Object> icons = Collections.emptyMap();
    private static boolean rotated;
    private static int renderType = -1;
    private static int blockX;
    private static int blockY;
    private static int blockZ;
    private static final double[] PANE_QUAD = new double[20];
    private static int paneCount;
    private static boolean hideTop;
    private static boolean hideBottom;
    private static Object tintedIcon;
    private static int tint;
    private static boolean errorLogged;

    static {
        try {
            Class<?> blm = Class.forName("blm");
            Class<?> aji = Class.forName("aji");
            WORLD = field(blm, "a");
            OVERRIDE = field(blm, "d");
            AO = field(blm, "x");
            String[] bounds = {"i", "k", "m", "j", "l", "n"};
            String[] rotate = {"w", "v", "r", "s", "u", "t"};
            for (int i = 0; i < 6; i++) {
                BOUNDS[i] = field(blm, bounds[i]);
                ROTATE[i] = field(blm, rotate[i]);
            }
            String[][] colors = {{"aq", "ar", "as", "at"}, {"au", "av", "aw", "ax"}, {"ay", "az", "aA", "aB"}};
            for (int c = 0; c < 3; c++) {
                for (int i = 0; i < 4; i++) {
                    COLORS[c][i] = field(blm, colors[c][i]);
                }
            }
            ICON_NAME = Class.forName("rf").getMethod("g");
            RENDER_TYPE = aji.getMethod("b");
            COLOR = aji.getMethod("d", Class.forName("ahl"), int.class, int.class, int.class);
            SET_BOUNDS = blm.getMethod("a", double.class, double.class, double.class, double.class, double.class, double.class);
            RENDER_STANDARD = blm.getMethod("q", aji, int.class, int.class, int.class);
            Class<?> bmh = Class.forName("bmh");
            TESSELLATOR = bmh.getField("a").get(null);
            SET_COLOR = bmh.getMethod("b", float.class, float.class, float.class);
            Method add = bmh.getMethod("a", double.class, double.class, double.class, double.class, double.class);
            ADD_VERTEX = MethodHandles.lookup().unreflect(add).asType(MethodType.methodType(void.class, Object.class, double.class, double.class, double.class, double.class, double.class));
            SNOW = Class.forName("ajn").getField("aC").get(null);
            for (int i = 0; i < SNOW_CLASSES.length; i++) {
                SNOW_TYPES[i] = Class.forName(SNOW_CLASSES[i]);
            }
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private BlockIcons() {
    }

    private static Field field(Class<?> owner, String name) throws Exception {
        Field f = owner.getDeclaredField(name);
        f.setAccessible(true);
        return f;
    }

    public static void setIcons(Map<String, Object> next) {
        icons = next;
    }

    private static void failed(Throwable ex) {
        if (!errorLogged) {
            errorLogged = true;
            OptimizerDebug.log("BlockIcons error: " + ex);
        }
    }

    private static boolean active(OptimizerConfig cfg) {
        return cfg.alternateBlocks || cfg.naturalTextures || cfg.betterGrass > 0 || CtmManager.active();
    }

    public static void begin(Object block, int x, int y, int z) {
        renderType = -1;
        paneCount = 0;
        hideTop = false;
        hideBottom = false;
        if (!active(OptimizerConfig.get())) {
            return;
        }
        try {
            renderType = ((Integer) RENDER_TYPE.invoke(block)).intValue();
            blockX = x;
            blockY = y;
            blockZ = z;
        } catch (Throwable ex) {
            failed(ex);
        }
    }

    public static void end(Object renderer, Object block, int x, int y, int z) {
        renderType = -1;
        tintedIcon = null;
        try {
            if (rotated) {
                rotated = false;
                for (Field f : ROTATE) {
                    f.setInt(renderer, 0);
                }
            }
            if (OptimizerConfig.get().betterSnow) {
                snow(renderer, block, x, y, z);
            }
        } catch (Throwable ex) {
            failed(ex);
        }
    }

    private static void snow(Object renderer, Object block, int x, int y, int z) throws Exception {
        Boolean candidate = SNOW_CANDIDATES.get(block.getClass());
        if (candidate == null) {
            boolean any = false;
            for (Class<?> t : SNOW_TYPES) {
                any |= t.isInstance(block);
            }
            candidate = Boolean.valueOf(any);
            SNOW_CANDIDATES.put(block.getClass(), candidate);
        }
        Object world = WORLD.get(renderer);
        if (!candidate.booleanValue() || world == null || OVERRIDE.get(renderer) != null) {
            return;
        }
        WorldView view = new WorldView(world);
        boolean near = view.block(x - 1, y, z) == SNOW || view.block(x + 1, y, z) == SNOW
            || view.block(x, y, z - 1) == SNOW || view.block(x, y, z + 1) == SNOW;
        if (near && view.opaque(x, y - 1, z)) {
            SET_BOUNDS.invoke(renderer, Double.valueOf(0), Double.valueOf(0), Double.valueOf(0), Double.valueOf(1), Double.valueOf(0.125), Double.valueOf(1));
            RENDER_STANDARD.invoke(renderer, SNOW, Integer.valueOf(x), Integer.valueOf(y), Integer.valueOf(z));
        }
    }

    public static Object pane(Object renderer, Object icon) {
        if (renderType != 18 && renderType != 41 || icon == null || !CtmManager.active()) {
            return icon;
        }
        try {
            Object world = WORLD.get(renderer);
            if (world == null || OVERRIDE.get(renderer) != null) {
                return icon;
            }
            Object tile = CtmManager.resolve((String) ICON_NAME.invoke(icon), new PaneView(world, blockX, blockY, blockZ), blockX, blockY, blockZ, 3, RIGHT[3], DOWN[3]);
            if (tile == null) {
                return icon;
            }
            WorldView view = new WorldView(world);
            hideTop = samePane(view, blockY + 1);
            hideBottom = samePane(view, blockY - 1);
            return tile;
        } catch (Throwable ex) {
            failed(ex);
            return icon;
        }
    }

    private static boolean samePane(WorldView view, int y) {
        return view.state(blockX, blockY, blockZ).equals(view.state(blockX, y, blockZ))
            && view.block(blockX - 1, blockY, blockZ) == view.block(blockX - 1, y, blockZ)
            && view.block(blockX + 1, blockY, blockZ) == view.block(blockX + 1, y, blockZ)
            && view.block(blockX, blockY, blockZ - 1) == view.block(blockX, y, blockZ - 1)
            && view.block(blockX, blockY, blockZ + 1) == view.block(blockX, y, blockZ + 1);
    }

    public static void paneVertex(Object tessellator, double x, double y, double z, double u, double v) throws Throwable {
        if (!hideTop && !hideBottom) {
            ADD_VERTEX.invokeExact(tessellator, x, y, z, u, v);
            return;
        }
        int at = paneCount * 5;
        PANE_QUAD[at] = x;
        PANE_QUAD[at + 1] = y;
        PANE_QUAD[at + 2] = z;
        PANE_QUAD[at + 3] = u;
        PANE_QUAD[at + 4] = v;
        paneCount = paneCount + 1 & 3;
        if (paneCount != 0) {
            return;
        }
        boolean flat = y == PANE_QUAD[1] && y == PANE_QUAD[6] && y == PANE_QUAD[11];
        if (flat && (y > blockY + 0.5 ? hideTop : hideBottom)) {
            return;
        }
        for (int i = 0; i < 20; i += 5) {
            ADD_VERTEX.invokeExact(tessellator, PANE_QUAD[i], PANE_QUAD[i + 1], PANE_QUAD[i + 2], PANE_QUAD[i + 3], PANE_QUAD[i + 4]);
        }
    }

    public static Object change(Object renderer, Object block, Object world, int x, int y, int z, int side, Object icon) {
        tintedIcon = null;
        OptimizerConfig cfg = OptimizerConfig.get();
        if (icon == null || world == null || side < 0 || side > 5 || !active(cfg)) {
            return icon;
        }
        try {
            if (OVERRIDE.get(renderer) != null) {
                return icon;
            }
            Object out = icon;
            String name = (String) ICON_NAME.invoke(icon);
            WorldView view = new WorldView(world);
            if (cfg.betterGrass > 0 && side >= 2) {
                String top = BetterGrass.topFor(name);
                Object t = top == null ? null : icons.get(top);
                if (t != null && BetterGrass.applies(name, view, x, y, z, side)) {
                    out = t;
                    if ("grass_top".equals(top)) {
                        tint = ((Integer) COLOR.invoke(block, world, Integer.valueOf(x), Integer.valueOf(y), Integer.valueOf(z))).intValue();
                    }
                    name = top;
                }
            }
            boolean needsTint = out != icon && "grass_top".equals(name);
            if (CtmManager.active()) {
                Object tile = CtmManager.resolve(name, view, x, y, z, side, RIGHT[side], DOWN[side]);
                if (tile != null) {
                    out = tile;
                    name = (String) ICON_NAME.invoke(tile);
                }
            }
            if (needsTint) {
                tintedIcon = out;
            }
            if (renderType == 0 && (cfg.alternateBlocks || cfg.naturalTextures)) {
                int turn = cfg.naturalTextures ? NaturalTexturesManager.getTransform(name, x, y, z, side) & 3 : 0;
                if (turn == 0) {
                    turn = NaturalTexturesManager.getAlternateTurn(name, x, y, z, side);
                }
                if (turn != 0 && fullCube(renderer)) {
                    rotated = true;
                    ROTATE[side].setInt(renderer, TURN[turn]);
                }
            }
            return out;
        } catch (Throwable ex) {
            failed(ex);
            return icon;
        }
    }

    private static boolean fullCube(Object renderer) throws Exception {
        for (int i = 0; i < 6; i++) {
            if (BOUNDS[i].getDouble(renderer) != (i < 3 ? 0.0 : 1.0)) {
                return false;
            }
        }
        return true;
    }

    public static void tintFace(Object renderer, Object icon, float shade) {
        if (tintedIcon == null || icon != tintedIcon) {
            return;
        }
        tintedIcon = null;
        try {
            float[] rgb = {(tint >> 16 & 255) / 255f, (tint >> 8 & 255) / 255f, (tint & 255) / 255f};
            if (AO.getBoolean(renderer)) {
                for (int c = 0; c < 3; c++) {
                    for (Field f : COLORS[c]) {
                        f.setFloat(renderer, f.getFloat(renderer) * rgb[c]);
                    }
                }
            } else {
                SET_COLOR.invoke(TESSELLATOR, Float.valueOf(shade * rgb[0]), Float.valueOf(shade * rgb[1]), Float.valueOf(shade * rgb[2]));
            }
        } catch (Throwable ex) {
            failed(ex);
        }
    }
}