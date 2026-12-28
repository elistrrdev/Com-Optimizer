package dev.elistrr.optimizer;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import javax.imageio.ImageIO;

public final class AtlasTiles {
    public static final String GENERATED = "com_ctm/";

    private AtlasTiles() {
    }

    public static boolean isExtra(String path) {
        return path != null && (path.startsWith("optifine/") || path.startsWith("mcpatcher/") || path.startsWith(GENERATED));
    }

    public static boolean isGenerated(String path) {
        return path != null && path.startsWith(GENERATED);
    }

    public static Object resource(Class<?> resourceInterface, final Object location) {
        final String path = PackResourceReader.toResourcePath(String.valueOf(location).replace("minecraft:", ""));
        BufferedImage img = CtmManager.generatedImage(path);
        if (img == null) {
            return null;
        }
        final byte[] png;
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(img, "png", out);
            png = out.toByteArray();
        } catch (Throwable ex) {
            OptimizerDebug.log("AtlasTiles error: " + ex);
            return null;
        }
        return Proxy.newProxyInstance(resourceInterface.getClassLoader(), new Class<?>[]{resourceInterface}, new InvocationHandler() {
            @Override
            public Object invoke(Object self, Method m, Object[] args) {
                Class<?> type = m.getReturnType();
                if (type == InputStream.class) {
                    return new ByteArrayInputStream(png);
                }
                if (type == boolean.class) {
                    if ("equals".equals(m.getName())) {
                        return Boolean.valueOf(self == args[0]);
                    }
                    return Boolean.FALSE;
                }
                if (type == int.class) {
                    return Integer.valueOf(System.identityHashCode(self));
                }
                if (type == String.class) {
                    return path;
                }
                return type.isInstance(location) ? location : null;
            }
        });
    }

    static String tileName(String spec, String dir, String root) {
        String t = spec.trim().replace('\\', '/');
        if (t.endsWith(".png")) {
            t = t.substring(0, t.length() - 4);
        }
        if (t.startsWith("minecraft:")) {
            t = t.substring(10);
        }
        if (t.startsWith("assets/minecraft/")) {
            t = t.substring(17);
        }
        if (t.startsWith("~/")) {
            return root + t.substring(2);
        }
        if (t.startsWith("./")) {
            return dir + t.substring(2);
        }
        if (t.startsWith("textures/")) {
            return t.substring(9);
        }
        if (isExtra(t) || t.startsWith("blocks/") || t.startsWith("items/")) {
            return t;
        }
        return dir + t;
    }

    static String rootOf(String path) {
        return path.startsWith("mcpatcher/") ? "mcpatcher/" : "optifine/";
    }

    static boolean usable(int[] size) {
        return size != null && size[0] >= 16 && Math.min(Integer.lowestOneBit(size[0]), Integer.lowestOneBit(size[1])) >= 16;
    }
}