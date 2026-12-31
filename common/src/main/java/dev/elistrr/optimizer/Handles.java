package dev.elistrr.optimizer;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class Handles {
    private static final MethodHandles.Lookup LOOKUP = MethodHandles.lookup();

    private Handles() {
    }

    public static MethodHandle getter(String owner, String name) throws Exception {
        Field f = Class.forName(owner).getDeclaredField(name);
        f.setAccessible(true);
        return generic(LOOKUP.unreflectGetter(f));
    }

    public static MethodHandle method(String owner, String name, Class<?>... params) throws Exception {
        return generic(raw(owner, name, params));
    }

    public static MethodHandle raw(String owner, String name, Class<?>... params) throws Exception {
        Method m = Class.forName(owner).getDeclaredMethod(name, params);
        m.setAccessible(true);
        return LOOKUP.unreflect(m);
    }

    public static MethodHandle generic(MethodHandle handle) {
        java.lang.invoke.MethodType type = handle.type();
        for (int i = 0; i < type.parameterCount(); i++) {
            if (!type.parameterType(i).isPrimitive()) {
                type = type.changeParameterType(i, Object.class);
            }
        }
        if (!type.returnType().isPrimitive()) {
            type = type.changeReturnType(Object.class);
        }
        return handle.asType(type);
    }
}