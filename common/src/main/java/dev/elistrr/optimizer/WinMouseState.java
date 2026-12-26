package dev.elistrr.optimizer;

import java.lang.reflect.Method;

public final class WinMouseState {
    private static boolean initialized = false;
    private static boolean available = false;
    private static Method mInvoke;
    private static Object fnGetAsyncKeyState;

    private WinMouseState() {
    }

    private static void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        try {
            Class<?> nativeLibCls = Class.forName("com.sun.jna.NativeLibrary");
            Class<?> functionCls = Class.forName("com.sun.jna.Function");
            Method getInstance = nativeLibCls.getMethod("getInstance", String.class);
            Object user32 = getInstance.invoke(null, "user32");
            Method mGetFunction = user32.getClass().getMethod("getFunction", String.class);
            fnGetAsyncKeyState = mGetFunction.invoke(user32, "GetAsyncKeyState");
            mInvoke = functionCls.getMethod("invoke", Class.class, Object[].class);
            Object probe = mInvoke.invoke(fnGetAsyncKeyState, Short.class, new Object[]{Integer.valueOf(0x05)});
            if (probe instanceof Short) {
                available = true;
                OptimizerDebug.log("WinMouseState ready (user32.GetAsyncKeyState)");
            } else {
                available = false;
                OptimizerDebug.log("WinMouseState unexpected return: " + (probe != null ? probe.getClass().getName() : "null"));
            }
        } catch (Throwable ex) {
            available = false;
            OptimizerDebug.log("WinMouseState unavailable: " + ex);
        }
    }

    public static boolean isAvailable() {
        init();
        return available;
    }

    public static boolean isXButtonDown(int mouseBtn) {
        int vk;
        if (mouseBtn == 3) {
            vk = 0x05;
        } else if (mouseBtn == 4) {
            vk = 0x06;
        } else {
            return false;
        }
        init();
        if (!available) {
            return false;
        }
        try {
            Object state = mInvoke.invoke(fnGetAsyncKeyState, Short.class, new Object[]{Integer.valueOf(vk)});
            return state instanceof Short && (((Short) state).shortValue() & 0x8000) != 0;
        } catch (Throwable ignored) {
            return false;
        }
    }
}