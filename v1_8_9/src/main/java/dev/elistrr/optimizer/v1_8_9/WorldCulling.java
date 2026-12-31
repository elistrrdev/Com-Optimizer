package dev.elistrr.optimizer.v1_8_9;

import dev.elistrr.optimizer.CullHolder;
import dev.elistrr.optimizer.CullState;
import dev.elistrr.optimizer.EntityCulling;
import dev.elistrr.optimizer.Handles;
import dev.elistrr.optimizer.OptimizerConfig;
import dev.elistrr.optimizer.OptimizerDebug;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;

public final class WorldCulling implements EntityCulling.Blocks {
    private static final WorldCulling BLOCKS = new WorldCulling();
    private static final double MARGIN = 0.5;
    private static final double TILE_MARGIN = 0.4;
    private static final int FULL_BRIGHT = 15728880;
    private static final Class<?>[] DRAWN_ENTITIES;
    private static final Class<?>[] DRAWN_TILES;
    private static final Class<?> LIVING;
    private static final Class<?> ARMOR_STAND;
    private static final Class<?> CHEST;
    private static final Class<?> BANNER;
    private static final Class<?> LEAVES;
    private static final MethodHandle BLOCK;
    private static final MethodHandle OPAQUE;
    private static final MethodHandle CAMERA;
    private static final MethodHandle VEC_X;
    private static final MethodHandle VEC_Y;
    private static final MethodHandle VEC_Z;
    private static final MethodHandle ORIGIN_X;
    private static final MethodHandle ORIGIN_Y;
    private static final MethodHandle ORIGIN_Z;
    private static final MethodHandle VIEWER;
    private static final MethodHandle OUTLINES;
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
    private static final MethodHandle COLOR;
    private static final MethodHandle TILE_WORLD;
    private static final MethodHandle TILE_POS;
    private static final MethodHandle POS_X;
    private static final MethodHandle POS_Y;
    private static final MethodHandle POS_Z;
    private static boolean failed = false;

    static {
        try {
            Class<?> pos = Class.forName("cj");
            Class<?> entity = Class.forName("pk");
            DRAWN_ENTITIES = types("ug", "ue", "uk", "uf", "ur", "uv", "vt", "vj");
            DRAWN_TILES = types("akv", "alu");
            LIVING = Class.forName("ps");
            ARMOR_STAND = Class.forName("um");
            CHEST = Class.forName("aky");
            BANNER = Class.forName("aku");
            LEAVES = Class.forName("ahs");
            MethodHandle newPos = MethodHandles.lookup().unreflectConstructor(pos.getConstructor(int.class, int.class, int.class));
            MethodHandle state = MethodHandles.collectArguments(Handles.raw("adm", "p", pos), 1, newPos);
            BLOCK = Handles.generic(MethodHandles.filterReturnValue(state, Handles.raw("alz", "c")));
            OPAQUE = Handles.method("afh", "c");
            CAMERA = Handles.getter("auz", "e");
            VEC_X = Handles.getter("aui", "a");
            VEC_Y = Handles.getter("aui", "b");
            VEC_Z = Handles.getter("aui", "c");
            ORIGIN_X = Handles.getter("bhc", "b");
            ORIGIN_Y = Handles.getter("bhc", "c");
            ORIGIN_Z = Handles.getter("bhc", "d");
            VIEWER = Handles.getter("biu", "c");
            OUTLINES = Handles.getter("biu", "r");
            RIDER = Handles.getter("pk", "l");
            MOUNT = Handles.getter("pk", "m");
            IGNORES_FRUSTUM = Handles.getter("pk", "ah");
            LEASHED = Handles.method("ps", "cc");
            WORLD = Handles.getter("pk", "o");
            BOX = Handles.method("pk", "aR");
            MIN_X = Handles.getter("aug", "a");
            MIN_Y = Handles.getter("aug", "b");
            MIN_Z = Handles.getter("aug", "c");
            MAX_X = Handles.getter("aug", "d");
            MAX_Y = Handles.getter("aug", "e");
            MAX_Z = Handles.getter("aug", "f");
            X = Handles.getter("pk", "s");
            Y = Handles.getter("pk", "t");
            Z = Handles.getter("pk", "u");
            LAST_X = Handles.getter("pk", "P");
            LAST_Y = Handles.getter("pk", "Q");
            LAST_Z = Handles.getter("pk", "R");
            SNEAKING = Handles.method("pk", "av");
            BURNING = Handles.method("pk", "at");
            BRIGHTNESS = Handles.method("pk", "b", float.class);
            RENDERER = Handles.method("biu", "a", entity);
            HAS_NAME = Handles.method("biv", "b", entity);
            DRAW_NAME = Handles.method("biv", "a", entity, double.class, double.class, double.class);
            LIGHTMAP_UNIT = Handles.getter("bqs", "r");
            LIGHTMAP = Handles.method("bqs", "a", int.class, float.class, float.class);
            COLOR = Handles.method("bfl", "c", float.class, float.class, float.class, float.class);
            TILE_WORLD = Handles.getter("bhc", "f");
            TILE_POS = Handles.method("akw", "v");
            POS_X = Handles.method("df", "n");
            POS_Y = Handles.method("df", "o");
            POS_Z = Handles.method("df", "p");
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
            OptimizerDebug.log("1.8.9 entity culling error: " + ex);
        }
    }

    public static boolean hideEntity(Object manager, Object entity, float partialTicks) {
        if (failed || !OptimizerConfig.get().entityCulling) {
            return false;
        }
        try {
            CullState s = ((CullHolder) entity).optCullState();
            if (s.kind == CullState.UNKNOWN) {
                s.kind = isAny(DRAWN_ENTITIES, entity) ? CullState.ALWAYS_DRAWN : ARMOR_STAND.isInstance(entity) ? CullState.WIDE : CullState.NORMAL;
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
            || (boolean) OUTLINES.invokeExact(manager)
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
        double margin = s.kind == CullState.WIDE ? 1.0 : MARGIN;
        double minY = (double) MIN_Y.invokeExact(box);
        double maxY = (double) MAX_Y.invokeExact(box);
        if (s.kind == CullState.WIDE) {
            maxY = Math.max(maxY, minY + 2.0);
        }
        return check(
            s, (Object) WORLD.invokeExact(entity),
            (double) MIN_X.invokeExact(box) - margin + Math.min(0.0, moveX),
            minY - MARGIN + Math.min(0.0, moveY),
            (double) MIN_Z.invokeExact(box) - margin + Math.min(0.0, moveZ),
            (double) MAX_X.invokeExact(box) + margin + Math.max(0.0, moveX),
            maxY + MARGIN + Math.max(0.0, moveY),
            (double) MAX_Z.invokeExact(box) + margin + Math.max(0.0, moveZ)
        );
    }

    private static boolean check(
        CullState s, Object world,
        double minX, double minY, double minZ,
        double maxX, double maxY, double maxZ
    ) throws Throwable {
        Object camera = (Object) CAMERA.invokeExact();
        return EntityCulling.check(
            s, BLOCKS, world,
            (double) ORIGIN_X.invokeExact() + (double) VEC_X.invokeExact(camera),
            (double) ORIGIN_Y.invokeExact() + (double) VEC_Y.invokeExact(camera),
            (double) ORIGIN_Z.invokeExact() + (double) VEC_Z.invokeExact(camera),
            minX, minY, minZ, maxX, maxY, maxZ
        );
    }

    private static void drawName(Object manager, Object entity, float partialTicks) throws Throwable {
        Object renderer = (Object) RENDERER.invokeExact(manager, entity);
        if (renderer == null || !(boolean) HAS_NAME.invokeExact(renderer, entity) || (boolean) SNEAKING.invokeExact(entity)) {
            return;
        }
        int light = (boolean) BURNING.invokeExact(entity) ? FULL_BRIGHT : (int) BRIGHTNESS.invokeExact(entity, partialTicks);
        LIGHTMAP.invokeExact((int) LIGHTMAP_UNIT.invokeExact(), (float) (light % 65536), (float) (light / 65536));
        COLOR.invokeExact(1.0f, 1.0f, 1.0f, 1.0f);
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
                s.kind = isAny(DRAWN_TILES, tile) ? CullState.ALWAYS_DRAWN : CHEST.isInstance(tile) || BANNER.isInstance(tile) ? CullState.WIDE : CullState.NORMAL;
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
        Object pos = (Object) TILE_POS.invokeExact(tile);
        if (world == null || pos == null) {
            return false;
        }
        int x = (int) POS_X.invokeExact(pos);
        int y = (int) POS_Y.invokeExact(pos);
        int z = (int) POS_Z.invokeExact(pos);
        int extraX = 0;
        int extraZ = 0;
        int extraY = 0;
        if (s.kind == CullState.WIDE) {
            if (CHEST.isInstance(tile)) {
                Object block = (Object) BLOCK.invokeExact(world, x, y, z);
                extraX = (Object) BLOCK.invokeExact(world, x + 1, y, z) == block ? 1 : 0;
                extraZ = (Object) BLOCK.invokeExact(world, x, y, z + 1) == block ? 1 : 0;
            } else {
                extraY = 1;
            }
        }
        return check(
            s, world,
            x - TILE_MARGIN, y - TILE_MARGIN - extraY, z - TILE_MARGIN,
            x + 1 + TILE_MARGIN + extraX, y + 1 + TILE_MARGIN + extraY, z + 1 + TILE_MARGIN + extraZ
        );
    }
}