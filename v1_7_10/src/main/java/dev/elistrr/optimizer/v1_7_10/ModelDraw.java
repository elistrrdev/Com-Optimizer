package dev.elistrr.optimizer.v1_7_10;

import dev.elistrr.optimizer.Handles;

import java.lang.invoke.MethodHandle;

public final class ModelDraw {
    private static final MethodHandle BEGIN;
    private static final MethodHandle DRAW;
    private static final Object TESSELLATOR;

    static {
        try {
            BEGIN = Handles.method("bmh", "b");
            DRAW = Handles.method("bmh", "a");
            TESSELLATOR = Class.forName("bmh").getField("a").get(null);
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private ModelDraw() {
    }

    public static void begin() throws Throwable {
        begin(TESSELLATOR);
    }

    public static int draw() throws Throwable {
        return draw(TESSELLATOR);
    }

    public static void begin(Object tessellator) throws Throwable {
        BEGIN.invokeExact(tessellator);
    }

    public static int draw(Object tessellator) throws Throwable {
        return (int) DRAW.invokeExact(tessellator);
    }
}