package dev.elistrr.optimizer.v1_8_9;

import dev.elistrr.optimizer.AtlasTiles;
import dev.elistrr.optimizer.CitManager;
import dev.elistrr.optimizer.CtmManager;
import dev.elistrr.optimizer.OptimizerConfig;
import dev.elistrr.optimizer.OptimizerDebug;
import dev.elistrr.optimizer.PackResourceReader;
import dev.elistrr.optimizer.SpriteIndex;
import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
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

    public static void register(Object map) {
        try {
            Class<?> ave = Class.forName("ave");
            Class<?> jy = Class.forName("jy");
            Object mc = ave.getMethod("A").invoke(null);
            Field dir = ave.getDeclaredField("v");
            dir.setAccessible(true);
            OptimizerConfig cfg = OptimizerConfig.get();
            cfg.initOnce((File) dir.get(mc));
            PackResourceReader.refreshPacks(ave.getMethod("R").invoke(mc), "b");
            Set<String> names = new LinkedHashSet<String>(CtmManager.prepare());
            names.addAll(CitManager.prepare());
            ctmStitched = cfg.connectedTextures > 0;
            citStitched = cfg.customItems;
            Constructor<?> location = jy.getConstructor(String.class);
            Method add = map.getClass().getMethod("a", jy);
            for (String name : names) {
                if (AtlasTiles.isExtra(name)) {
                    add.invoke(map, location.newInstance(name));
                }
            }
        } catch (Throwable ex) {
            OptimizerDebug.log("1.8.9 atlas register error: " + ex);
        }
    }

    public static void loaded(Object map) {
        try {
            Class<?> bmi = Class.forName("bmi");
            Field uploaded = Class.forName("bmh").getDeclaredField("k");
            uploaded.setAccessible(true);
            Method minU = bmi.getMethod("e");
            Method maxU = bmi.getMethod("f");
            Method minV = bmi.getMethod("g");
            Method maxV = bmi.getMethod("h");
            List<SpriteIndex.Entry> entries = new ArrayList<SpriteIndex.Entry>();
            for (Map.Entry<?, ?> e : ((Map<?, ?>) uploaded.get(map)).entrySet()) {
                Object s = e.getValue();
                entries.add(new SpriteIndex.Entry(s, String.valueOf(e.getKey()), ((Float) minU.invoke(s)).floatValue(),
                    ((Float) maxU.invoke(s)).floatValue(), ((Float) minV.invoke(s)).floatValue(), ((Float) maxV.invoke(s)).floatValue()));
            }
            final SpriteIndex index = new SpriteIndex(entries);
            CtmManager.bind(new CtmManager.SpriteLookup() {
                @Override
                public Object find(String name) {
                    return name.isEmpty() ? null : index.get(name);
                }
            });
            CitManager.bind();
            BlockQuads.setIndex(index);
            ItemModels.setIndex(index);
        } catch (Throwable ex) {
            OptimizerDebug.log("1.8.9 atlas index error: " + ex);
        }
    }

    public static Object extraLocation(Object location, int level) throws Exception {
        Class<?> jy = Class.forName("jy");
        String path = (String) jy.getMethod("a").invoke(location);
        if (!AtlasTiles.isExtra(path)) {
            return null;
        }
        return jy.getConstructor(String.class).newInstance(path + (level == 0 ? "" : "." + level) + ".png");
    }
}