package dev.elistrr.optimizer.v1_7_10;

import dev.elistrr.optimizer.DynamicLights;
import dev.elistrr.optimizer.Handles;
import java.lang.invoke.MethodHandle;

public final class BlockLight {
    private static final MethodHandle BLOCK;
    private static final MethodHandle OPAQUE;

    static {
        try {
            BLOCK = Handles.method("ahl", "a", int.class, int.class, int.class);
            OPAQUE = Handles.method("aji", "c");
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private BlockLight() {
    }

    public static int boost(Object world, int x, int y, int z, int packed) {
        int level = DynamicLights.levelAt(x, y, z);
        if (!DynamicLights.brighter(packed, level)) {
            return packed;
        }
        try {
            Object block = (Object) BLOCK.invokeExact(world, x, y, z);
            return (boolean) OPAQUE.invokeExact(block) ? packed : DynamicLights.withLevel(packed, level);
        } catch (Throwable ignored) {
            return packed;
        }
    }
}