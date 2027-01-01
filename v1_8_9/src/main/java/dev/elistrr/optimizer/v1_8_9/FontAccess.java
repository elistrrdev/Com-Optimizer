package dev.elistrr.optimizer.v1_8_9;

import dev.elistrr.optimizer.Handles;

import java.lang.invoke.MethodHandle;

public final class FontAccess {
    private static final MethodHandle TEXTURES;
    private static final MethodHandle ASCII;
    private static final MethodHandle BIND;
    private static final MethodHandle TEXTURE_ON;
    private static final MethodHandle COLOR;

    static {
        try {
            TEXTURES = Handles.getter("avn", "h");
            ASCII = Handles.getter("avn", "g");
            BIND = Handles.method("bmj", "a", Class.forName("jy"));
            TEXTURE_ON = Handles.method("bfl", "w");
            COLOR = Handles.method("bfl", "c", float.class, float.class, float.class, float.class);
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private FontAccess() {
    }

    public static void bindAscii(Object font) throws Throwable {
        BIND.invokeExact((Object) TEXTURES.invokeExact(font), (Object) ASCII.invokeExact(font));
    }

    public static void textureOn() throws Throwable {
        TEXTURE_ON.invokeExact();
    }

    public static void color(float r, float g, float b, float a) throws Throwable {
        COLOR.invokeExact(r, g, b, a);
    }
}