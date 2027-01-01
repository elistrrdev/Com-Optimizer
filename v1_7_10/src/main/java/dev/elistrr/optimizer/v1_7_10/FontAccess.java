package dev.elistrr.optimizer.v1_7_10;

import dev.elistrr.optimizer.Handles;

import java.lang.invoke.MethodHandle;

public final class FontAccess {
    private static final MethodHandle TEXTURES;
    private static final MethodHandle ASCII;
    private static final MethodHandle BIND;

    static {
        try {
            TEXTURES = Handles.getter("bbu", "h");
            ASCII = Handles.getter("bbu", "g");
            BIND = Handles.method("bqf", "a", Class.forName("bqx"));
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private FontAccess() {
    }

    public static void bindAscii(Object font) throws Throwable {
        BIND.invokeExact((Object) TEXTURES.invokeExact(font), (Object) ASCII.invokeExact(font));
    }
}