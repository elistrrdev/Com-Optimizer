package dev.elistrr.optimizer.v1_8_9;

import dev.elistrr.optimizer.DynamicLights;
import dev.elistrr.optimizer.Handles;
import java.lang.invoke.MethodHandle;

public final class BlockLight {
    private static final MethodHandle X;
    private static final MethodHandle Y;
    private static final MethodHandle Z;
    private static final MethodHandle STATE;
    private static final MethodHandle BLOCK;
    private static final MethodHandle OPAQUE;
    public static boolean marking;

    static {
        try {
            X = Handles.method("df", "n");
            Y = Handles.method("df", "o");
            Z = Handles.method("df", "p");
            STATE = Handles.method("adq", "p", Class.forName("cj"));
            BLOCK = Handles.method("alz", "c");
            OPAQUE = Handles.method("afh", "c");
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private BlockLight() {
    }

    public static int x(Object pos) throws Throwable {
        return (int) X.invokeExact(pos);
    }

    public static int y(Object pos) throws Throwable {
        return (int) Y.invokeExact(pos);
    }

    public static int z(Object pos) throws Throwable {
        return (int) Z.invokeExact(pos);
    }

    public static int boost(Object world, Object pos, int packed) {
        try {
            int level = DynamicLights.levelAt(x(pos), y(pos), z(pos));
            if (!DynamicLights.brighter(packed, level)) {
                return packed;
            }
            Object state = (Object) STATE.invokeExact(world, pos);
            Object block = (Object) BLOCK.invokeExact(state);
            return (boolean) OPAQUE.invokeExact(block) ? packed : DynamicLights.withLevel(packed, level);
        } catch (Throwable ignored) {
            return packed;
        }
    }
}