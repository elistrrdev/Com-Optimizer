package dev.elistrr.optimizer.v1_7_10;

import dev.elistrr.optimizer.CullHolder;
import dev.elistrr.optimizer.CullState;
import dev.elistrr.optimizer.EntityCulling;
import dev.elistrr.optimizer.Handles;
import dev.elistrr.optimizer.OptimizerConfig;
import dev.elistrr.optimizer.OptimizerDebug;

import org.lwjgl.opengl.GL11;

import java.lang.invoke.MethodHandle;

public final class WorldCulling implements EntityCulling.Blocks {
    private static final WorldCulling BLOCKS = new WorldCulling();
    private static final double MARGIN = 0.5;
    private static final double TILE_MARGIN = 0.4;
    private static final int FULL_BRIGHT = 15728880;
    private static final Class<?>[] DRAWN_ENTITIES;
    private static final Class<?>[] DRAWN_TILES;
    private static final Class<?> LIVING;
    private static final Class<?> NAMED;
    private static final Class<?> CHEST;
    private static final Class<?> LEAVES;
    private static final MethodHandle BLOCK;
    private static final MethodHandle OPAQUE;
    private static final MethodHandle CAMERA_X;
    private static final MethodHandle CAMERA_Y;
    private static final MethodHandle CAMERA_Z;
    private static final MethodHandle ORIGIN_X;
    private static final MethodHandle ORIGIN_Y;
    private static final MethodHandle ORIGIN_Z;
    private static final MethodHandle VIEWER;
    private static final MethodHandle RIDER;
    private static final MethodHandle MOUNT;
    private static final MethodHandle IGNORES_FRUSTUM;
    private static final MethodHandle LEASHED;
    private static final MethodHandle WORLD;
    private static final MethodHandle BOX;
    private static final MethodHandle MIN_X;
    private static final MethodHandle MIN_Y;
    private static final MethodHandle MIN_Z;
    private static final MethodHandle MAX_X;
    private static final MethodHandle MAX_Y;
    private static final MethodHandle MAX_Z;
    private static final MethodHandle X;
    private static final MethodHandle Y;
    private static final MethodHandle Z;
    private static final MethodHandle LAST_X;
    private static final MethodHandle LAST_Y;
    private static final MethodHandle LAST_Z;
    private static final MethodHandle SNEAKING;
    private static final MethodHandle BURNING;
    private static final MethodHandle BRIGHTNESS;
    private static final MethodHandle RENDERER;
    private static final MethodHandle HAS_NAME;
    private static final MethodHandle DRAW_NAME;
    private static final MethodHandle LIGHTMAP_UNIT;
    private static final MethodHandle LIGHTMAP;
    private static final MethodHandle TILE_WORLD;
    private static final MethodHandle TILE_X;
    private static final MethodHandle TILE_Y;
    private static final MethodHandle TILE_Z;
    private static boolean failed = false;

    static {
        try {
            Class<?> entity = Class.forName("sa");
            DRAWN_ENTITIES = types("xa", "wy", "xc", "wz", "xe", "xh", "xw");
            DRAWN_TILES = types("aoq", "aps");
            LIVING = Class.forName("sw");
            NAMED = Class.forName("sv");
            CHEST = Class.forName("aow");
            LEAVES = Class.forName("alt");
            BLOCK = Handles.method("ahb", "a", int.class, int.class, int.class);
            OPAQUE = Handles.method("aji", "c");
            CAMERA_X = Handles.getter("baj", "a");
            CAMERA_Y = Handles.getter("baj", "b");
            CAMERA_Z = Handles.getter("baj", "c");
            ORIGIN_X = Handles.getter("bmk", "b");
            ORIGIN_Y = Handles.getter("bmk", "c");
            ORIGIN_Z = Handles.getter("bmk", "d");
            VIEWER = Handles.getter("bnn", "h");
            RIDER = Handles.getter("sa", "l");
            MOUNT = Handles.getter("sa", "m");
            IGNORES_FRUSTUM = Handles.getter("sa", "ak");
            LEASHED = Handles.method("sw", "bN");
            WORLD = Handles.getter("sa", "o");
            BOX = Handles.getter("sa", "C");
            MIN_X = Handles.getter("azt", "a");
            MIN_Y = Handles.getter("azt", "b");
            MIN_Z = Handles.getter("azt", "c");
            MAX_X = Handles.getter("azt", "d");
            MAX_Y = Handles.getter("azt", "e");
            MAX_Z = Handles.getter("azt", "f");
            X = Handles.getter("sa", "s");
            Y = Handles.getter("sa", "t");
            Z = Handles.getter("sa", "u");
            LAST_X = Handles.getter("sa", "S");
            LAST_Y = Handles.getter("sa", "T");
            LAST_Z = Handles.getter("sa", "U");
            SNEAKING = Handles.method("sa", "an");
            BURNING = Handles.method("sa", "al");
            BRIGHTNESS = Handles.method("sa", "c", float.class);
            RENDERER = Handles.method("bnn", "a", entity);
            HAS_NAME = Handles.method("boh", "b", NAMED);
            DRAW_NAME = Handles.method("boh", "b", NAMED, double.class, double.class, double.class);
            LIGHTMAP_UNIT = Handles.getter("buu", "c");
            LIGHTMAP = Handles.method("buu", "a", int.class, float.class, float.class);
            TILE_WORLD = Handles.getter("bmk", "f");
            TILE_X = Handles.getter("aor", "c");
            TILE_Y = Handles.getter("aor", "d");
            TILE_Z = Handles.getter("aor", "e");
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private WorldCulling() {
    }

    private static Class<?>[] types(String... names) throws Exception {
        Class<?>[] out = new Class<?>[names.length];
        for (int i = 0; i < names.length; i++) {
            out[i] = Class.forName(names[i]);
        }
        return out;
    }

    private static boolean isAny(Class<?>[] types, Object o) {
        for (Class<?> type : types) {
            if (type.isInstance(o)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean solid(Object world, int x, int y, int z) {
        try {
            Object block = (Object) BLOCK.invokeExact(world, x, y, z);
            return (boolean) OPAQUE.invokeExact(block) && !LEAVES.isInstance(block);
        } catch (Throwable ex) {
            fail(ex);
            return false;
        }
    }

    private static void fail(Throwable ex) {
        if (!failed) {
            failed = true;
            OptimizerDebug.log("1.7.10 entity culling error: " + ex);
        }
    }

    public static boolean hideEntity(Object manager, Object entity, float partialTicks) {
        if (failed || !OptimizerConfig.get().entityCulling) {
            return false;
        }
        try {
            CullState s = ((CullHolder) entity).optCullState();
            if (s.kind == CullState.UNKNOWN) {
                s.kind = isAny(DRAWN_ENTITIES, entity) ? CullState.ALWAYS_DRAWN : CullState.NORMAL;
            }
            boolean hidden = s.kind != CullState.ALWAYS_DRAWN && !isSpecial(manager, entity)
                && (EntityCulling.isDue(s) ? checkEntity(s, entity) : EntityCulling.isHidden(s));
            EntityCulling.count(false, hidden);
            if (hidden) {
                drawName(manager, entity, partialTicks);
            }
            return hidden;
        } catch (Throwable ex) {
            fail(ex);
            return false;
        }
    }

    private static boolean isSpecial(Object manager, Object entity) throws Throwable {
        Object viewer = (Object) VIEWER.invokeExact(manager);
        return viewer == null || entity == viewer
            || (Object) RIDER.invokeExact(viewer) == entity
            || (Object) MOUNT.invokeExact(viewer) == entity
            || (boolean) IGNORES_FRUSTUM.invokeExact(entity)
            || LIVING.isInstance(entity) && (boolean) LEASHED.invokeExact(entity);
    }

    private static boolean checkEntity(CullState s, Object entity) throws Throwable {
        Object box = (Object) BOX.invokeExact(entity);
        double moveX = (double) LAST_X.invokeExact(entity) - (double) X.invokeExact(entity);
        double moveY = (double) LAST_Y.invokeExact(entity) - (double) Y.invokeExact(entity);
        double moveZ = (double) LAST_Z.invokeExact(entity) - (double) Z.invokeExact(entity);
        return check(
            s, (Object) WORLD.invokeExact(entity),
            (double) MIN_X.invokeExact(box) - MARGIN + Math.min(0.0, moveX),
            (double) MIN_Y.invokeExact(box) - MARGIN + Math.min(0.0, moveY),
            (double) MIN_Z.invokeExact(box) - MARGIN + Math.min(0.0, moveZ),
            (double) MAX_X.invokeExact(box) + MARGIN + Math.max(0.0, moveX),
            (double) MAX_Y.invokeExact(box) + MARGIN + Math.max(0.0, moveY),
            (double) MAX_Z.invokeExact(box) + MARGIN + Math.max(0.0, moveZ)
        );
    }

    private static boolean check(
        CullState s, Object world,
        double minX, double minY, double minZ,
        double maxX, double maxY, double maxZ
    ) throws Throwable {
        return EntityCulling.check(
            s, BLOCKS, world,
            (double) ORIGIN_X.invokeExact() + (float) CAMERA_X.invokeExact(),
            (double) ORIGIN_Y.invokeExact() + (float) CAMERA_Y.invokeExact(),
            (double) ORIGIN_Z.invokeExact() + (float) CAMERA_Z.invokeExact(),
            minX, minY, minZ, maxX, maxY, maxZ
        );
    }

    private static void drawName(Object manager, Object entity, float partialTicks) throws Throwable {
        if (!NAMED.isInstance(entity)) {
            return;
        }
        Object renderer = (Object) RENDERER.invokeExact(manager, entity);
        if (renderer == null || !(boolean) HAS_NAME.invokeExact(renderer, entity) || (boolean) SNEAKING.invokeExact(entity)) {
            return;
        }
        int light = (boolean) BURNING.invokeExact(entity) ? FULL_BRIGHT : (int) BRIGHTNESS.invokeExact(entity, partialTicks);
        LIGHTMAP.invokeExact((int) LIGHTMAP_UNIT.invokeExact(), (float) (light % 65536), (float) (light / 65536));
        GL11.glColor4f(1.0f, 1.0f, 1.0f, 1.0f);
        double lastX = (double) LAST_X.invokeExact(entity);
        double lastY = (double) LAST_Y.invokeExact(entity);
        double lastZ = (double) LAST_Z.invokeExact(entity);
        DRAW_NAME.invokeExact(
            renderer, entity,
            lastX + ((double) X.invokeExact(entity) - lastX) * partialTicks - (double) ORIGIN_X.invokeExact(),
            lastY + ((double) Y.invokeExact(entity) - lastY) * partialTicks - (double) ORIGIN_Y.invokeExact(),
            lastZ + ((double) Z.invokeExact(entity) - lastZ) * partialTicks - (double) ORIGIN_Z.invokeExact()
        );
    }

    public static boolean hideTile(Object dispatcher, Object tile) {
        if (failed || !OptimizerConfig.get().entityCulling) {
            return false;
        }
        try {
            CullState s = ((CullHolder) tile).optCullState();
            if (s.kind == CullState.UNKNOWN) {
                s.kind = isAny(DRAWN_TILES, tile) ? CullState.ALWAYS_DRAWN : CHEST.isInstance(tile) ? CullState.WIDE : CullState.NORMAL;
            }
            boolean hidden = s.kind != CullState.ALWAYS_DRAWN
                && (EntityCulling.isDue(s) ? checkTile(s, dispatcher, tile) : EntityCulling.isHidden(s));
            EntityCulling.count(true, hidden);
            return hidden;
        } catch (Throwable ex) {
            fail(ex);
            return false;
        }
    }

    private static boolean checkTile(CullState s, Object dispatcher, Object tile) throws Throwable {
        Object world = (Object) TILE_WORLD.invokeExact(dispatcher);
        if (world == null) {
            return false;
        }
        int x = (int) TILE_X.invokeExact(tile);
        int y = (int) TILE_Y.invokeExact(tile);
        int z = (int) TILE_Z.invokeExact(tile);
        int extraX = 0;
        int extraZ = 0;
        if (s.kind == CullState.WIDE) {
            Object block = (Object) BLOCK.invokeExact(world, x, y, z);
            extraX = (Object) BLOCK.invokeExact(world, x + 1, y, z) == block ? 1 : 0;
            extraZ = (Object) BLOCK.invokeExact(world, x, y, z + 1) == block ? 1 : 0;
        }
        return check(
            s, world,
            x - TILE_MARGIN, y - TILE_MARGIN, z - TILE_MARGIN,
            x + 1 + TILE_MARGIN + extraX, y + 1 + TILE_MARGIN, z + 1 + TILE_MARGIN + extraZ
        );
    }
}