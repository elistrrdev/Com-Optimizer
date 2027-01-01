package dev.elistrr.optimizer.v1_8_9;

import dev.elistrr.optimizer.Handles;

import java.lang.invoke.MethodHandle;

public final class ModelDraw {
    private static final MethodHandle BEGIN;
    private static final MethodHandle DRAW;
    private static final Object TESSELLATOR;
    private static final Object BUFFER;
    private static final Object FORMAT;

    static {
        try {
            BEGIN = Handles.method("bfd", "a", int.class, Class.forName("bmu"));
            DRAW = Handles.method("bfx", "b");
            TESSELLATOR = Class.forName("bfx").getMethod("a").invoke(null);
            BUFFER = Class.forName("bfx").getMethod("c").invoke(TESSELLATOR);
            FORMAT = Class.forName("bms").getField("c").get(null);
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private ModelDraw() {
    }

    public static void begin() throws Throwable {
        begin(BUFFER, 7, FORMAT);
    }

    public static void draw() throws Throwable {
        draw(TESSELLATOR);
    }

    public static void begin(Object buffer, int mode, Object format) throws Throwable {
        BEGIN.invokeExact(buffer, mode, format);
    }

    public static void draw(Object tessellator) throws Throwable {
        DRAW.invokeExact(tessellator);
    }
}