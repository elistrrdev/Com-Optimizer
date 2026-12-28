package dev.elistrr.optimizer.v1_8_9;

import dev.elistrr.optimizer.OptimizerConfig;
import java.lang.reflect.Method;
import java.util.concurrent.ConcurrentHashMap;

public final class SnowLayer {
    private static final String[] CLASSES = {"agt", "agu", "agx", "akd", "aje", "akl", "agb", "agi", "agw", "aia", "ajj", "akc"};
    private static final Class<?>[] TYPES = new Class<?>[CLASSES.length];
    private static final ConcurrentHashMap<Class<?>, Boolean> CANDIDATES = new ConcurrentHashMap<Class<?>, Boolean>();
    private static final Object SNOW;
    private static final Object SNOW_STATE;
    private static final Method BLOCK;
    private static final Method POS_X;
    private static final Method POS_Y;
    private static final Method POS_Z;

    static {
        try {
            for (int i = 0; i < CLASSES.length; i++) {
                TYPES[i] = Class.forName(CLASSES[i]);
            }
            Class<?> df = Class.forName("df");
            SNOW = Class.forName("afi").getField("aH").get(null);
            SNOW_STATE = Class.forName("afh").getMethod("Q").invoke(SNOW);
            BLOCK = Class.forName("alz").getMethod("c");
            POS_X = df.getMethod("n");
            POS_Y = df.getMethod("o");
            POS_Z = df.getMethod("p");
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private SnowLayer() {
    }

    public static Object stateFor(Object state, Object pos, Object world) throws Exception {
        if (!OptimizerConfig.get().betterSnow) {
            return null;
        }
        Object block = BLOCK.invoke(state);
        Boolean candidate = CANDIDATES.get(block.getClass());
        if (candidate == null) {
            boolean any = false;
            for (Class<?> t : TYPES) {
                any |= t.isInstance(block);
            }
            candidate = Boolean.valueOf(any);
            CANDIDATES.put(block.getClass(), candidate);
        }
        if (!candidate.booleanValue()) {
            return null;
        }
        int x = ((Integer) POS_X.invoke(pos)).intValue();
        int y = ((Integer) POS_Y.invoke(pos)).intValue();
        int z = ((Integer) POS_Z.invoke(pos)).intValue();
        WorldView view = new WorldView(world);
        boolean near = view.block(x - 1, y, z) == SNOW || view.block(x + 1, y, z) == SNOW
            || view.block(x, y, z - 1) == SNOW || view.block(x, y, z + 1) == SNOW;
        return near && view.opaque(x, y - 1, z) ? SNOW_STATE : null;
    }
}