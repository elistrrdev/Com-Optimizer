package dev.elistrr.optimizer.v1_7_10;

import dev.elistrr.optimizer.AtlasTiles;
import dev.elistrr.optimizer.CitManager;
import dev.elistrr.optimizer.CtmManager;
import dev.elistrr.optimizer.OptimizerConfig;
import dev.elistrr.optimizer.OptimizerDebug;
import dev.elistrr.optimizer.PackResourceReader;
import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public final class AtlasHook {
    private static boolean ctmStitched;
    private static boolean citStitched;

    private AtlasHook() {
    }

    public static boolean needsReload() {
        OptimizerConfig cfg = OptimizerConfig.get();
        return cfg.connectedTextures > 0 && !ctmStitched || cfg.customItems && !citStitched;
    }

    private static Field field(String name) throws Exception {
        Field f = Class.forName("bpz").getDeclaredField(name);
        f.setAccessible(true);
        return f;
    }

    @SuppressWarnings("unchecked")
    public static void register(Object map) {
        try {
            Class<?> bao = Class.forName("bao");
            Object mc = bao.getMethod("B").invoke(null);
            OptimizerConfig cfg = OptimizerConfig.get();
            cfg.initOnce((File) bao.getField("w").get(mc));
            PackResourceReader.refreshPacks(bao.getMethod("R").invoke(mc), "b");
            boolean items = field("h").getInt(map) == 1;
            Set<String> names;
            if (items) {
                names = CitManager.prepare();
                citStitched = cfg.customItems;
            } else {
                names = CtmManager.prepare();
                ctmStitched = cfg.connectedTextures > 0;
            }
            Map<String, Object> registered = (Map<String, Object>) field("f").get(map);
            Constructor<?> sprite = Class.forName("bqd").getDeclaredConstructor(String.class);
            sprite.setAccessible(true);
            for (String name : names) {
                if (AtlasTiles.isExtra(name) && !registered.containsKey(name)) {
                    registered.put(name, sprite.newInstance(name));
                }
            }
        } catch (Throwable ex) {
            OptimizerDebug.log("1.7.10 atlas register error: " + ex);
        }
    }

    public static void loaded(Object map) {
        try {
            final Map<String, Object> icons = new HashMap<String, Object>();
            for (Map.Entry<?, ?> e : ((Map<?, ?>) field("g").get(map)).entrySet()) {
                icons.put(String.valueOf(e.getKey()), e.getValue());
            }
            if (field("h").getInt(map) == 1) {
                Map<String, Object> items = new HashMap<String, Object>(icons);
                for (Map.Entry<String, Object> e : icons.entrySet()) {
                    items.put("items/" + e.getKey(), e.getValue());
                }
                ItemIcons.setIcons(items);
                CitManager.bind();
                return;
            }
            BlockIcons.setIcons(icons);
            CtmManager.bind(new CtmManager.SpriteLookup() {
                @Override
                public Object find(String name) {
                    return icons.get(name.startsWith("blocks/") ? name.substring(7) : name);
                }
            });
        } catch (Throwable ex) {
            OptimizerDebug.log("1.7.10 atlas index error: " + ex);
        }
    }

    public static Object extraLocation(Object location, int level) throws Exception {
        Class<?> bqx = Class.forName("bqx");
        String path = (String) bqx.getMethod("a").invoke(location);
        if (!AtlasTiles.isExtra(path)) {
            return null;
        }
        return bqx.getConstructor(String.class).newInstance(path + (level == 0 ? "" : "." + level) + ".png");
    }
}