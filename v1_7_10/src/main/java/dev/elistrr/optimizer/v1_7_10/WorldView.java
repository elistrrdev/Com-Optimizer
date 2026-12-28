package dev.elistrr.optimizer.v1_7_10;

import dev.elistrr.optimizer.BlockView;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class WorldView implements BlockView {
    private static final Method BLOCK;
    private static final Method META;
    private static final Method OPAQUE;
    private static final Method MATERIAL;
    private static final Method BIOME;
    private static final Field BIOME_NAME;
    private static final Object REGISTRY;
    private static final Method NAME;
    private static final Method ID;

    static {
        try {
            Class<?> ahl = Class.forName("ahl");
            Class<?> aji = Class.forName("aji");
            BLOCK = ahl.getMethod("a", int.class, int.class, int.class);
            META = ahl.getMethod("e", int.class, int.class, int.class);
            OPAQUE = aji.getMethod("c");
            MATERIAL = aji.getMethod("o");
            BIOME = ahl.getMethod("a", int.class, int.class);
            BIOME_NAME = Class.forName("ahu").getField("af");
            REGISTRY = aji.getField("c").get(null);
            NAME = Class.forName("cw").getMethod("c", Object.class);
            ID = aji.getMethod("b", aji);
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private final Object world;

    public WorldView(Object world) {
        this.world = world;
    }

    @Override
    public Object block(int x, int y, int z) {
        try {
            return BLOCK.invoke(world, Integer.valueOf(x), Integer.valueOf(y), Integer.valueOf(z));
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    @Override
    public int meta(int x, int y, int z) {
        try {
            return ((Integer) META.invoke(world, Integer.valueOf(x), Integer.valueOf(y), Integer.valueOf(z))).intValue();
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    @Override
    public Object state(int x, int y, int z) {
        return Integer.valueOf(blockId(block(x, y, z)) << 4 | meta(x, y, z) & 15);
    }

    @Override
    public boolean opaque(int x, int y, int z) {
        try {
            return ((Boolean) OPAQUE.invoke(block(x, y, z))).booleanValue();
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    @Override
    public Object material(int x, int y, int z) {
        try {
            return MATERIAL.invoke(block(x, y, z));
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    @Override
    public String biome(int x, int y, int z) {
        try {
            return (String) BIOME_NAME.get(BIOME.invoke(world, Integer.valueOf(x), Integer.valueOf(z)));
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    @Override
    public String blockName(Object block) {
        try {
            String n = String.valueOf(NAME.invoke(REGISTRY, block));
            return n.startsWith("minecraft:") ? n.substring(10) : n;
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    @Override
    public int blockId(Object block) {
        try {
            return ((Integer) ID.invoke(null, block)).intValue();
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    @Override
    public String stateText(int x, int y, int z) {
        return null;
    }
}