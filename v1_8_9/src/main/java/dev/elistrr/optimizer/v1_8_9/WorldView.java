package dev.elistrr.optimizer.v1_8_9;

import dev.elistrr.optimizer.BlockView;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class WorldView implements BlockView {
    private static final Constructor<?> POS;
    private static final Method STATE;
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
            Class<?> cj = Class.forName("cj");
            Class<?> adq = Class.forName("adq");
            Class<?> alz = Class.forName("alz");
            Class<?> afh = Class.forName("afh");
            POS = cj.getConstructor(int.class, int.class, int.class);
            STATE = adq.getMethod("p", cj);
            BLOCK = alz.getMethod("c");
            META = afh.getMethod("c", alz);
            OPAQUE = afh.getMethod("c");
            MATERIAL = afh.getMethod("t");
            BIOME = adq.getMethod("b", cj);
            BIOME_NAME = Class.forName("ady").getField("ah");
            REGISTRY = afh.getField("c").get(null);
            NAME = Class.forName("cx").getMethod("c", Object.class);
            ID = afh.getMethod("a", afh);
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private final Object world;

    public WorldView(Object world) {
        this.world = world;
    }

    public static Object pos(int x, int y, int z) {
        try {
            return POS.newInstance(Integer.valueOf(x), Integer.valueOf(y), Integer.valueOf(z));
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    public static String nameOf(Object block) {
        try {
            String n = String.valueOf(NAME.invoke(REGISTRY, block));
            return n.startsWith("minecraft:") ? n.substring(10) : n;
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    @Override
    public Object state(int x, int y, int z) {
        try {
            return STATE.invoke(world, pos(x, y, z));
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    @Override
    public Object block(int x, int y, int z) {
        try {
            return BLOCK.invoke(state(x, y, z));
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    @Override
    public int meta(int x, int y, int z) {
        try {
            Object s = state(x, y, z);
            return ((Integer) META.invoke(BLOCK.invoke(s), s)).intValue();
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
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
            return (String) BIOME_NAME.get(BIOME.invoke(world, pos(x, y, z)));
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    @Override
    public String blockName(Object block) {
        return nameOf(block);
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
        return String.valueOf(state(x, y, z));
    }
}