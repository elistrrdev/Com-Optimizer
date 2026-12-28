package dev.elistrr.optimizer.v1_8_9;

import dev.elistrr.optimizer.CitManager;
import dev.elistrr.optimizer.OptimizerDebug;
import dev.elistrr.optimizer.SpriteIndex;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ItemModels {
    private static final Map<String, Object> MODELS = new HashMap<String, Object>();
    private static final Set<Object> OURS = Collections.newSetFromMap(new IdentityHashMap<Object, Boolean>());
    private static SpriteIndex index;
    private static boolean errorLogged;
    private static final Constructor<?> QUAD;
    private static final Constructor<?> MODEL;
    private static final Object[] FACES;
    private static final Method GUI_3D;
    private static final Method BUILT_IN;
    private static final Method PARTICLE;
    private static final Method TRANSFORMS;
    private static final Method SPRITE_NAME;
    private static final Method FRAME;
    private static final Method WIDTH;
    private static final Method HEIGHT;

    static {
        try {
            Class<?> cq = Class.forName("cq");
            Class<?> boq = Class.forName("boq");
            Class<?> bmi = Class.forName("bmi");
            QUAD = Class.forName("bgg").getConstructor(int[].class, int.class, cq);
            MODEL = Class.forName("bow").getConstructor(List.class, List.class, boolean.class, boolean.class, bmi, Class.forName("bgr"));
            FACES = cq.getEnumConstants();
            GUI_3D = boq.getMethod("c");
            BUILT_IN = boq.getMethod("d");
            PARTICLE = boq.getMethod("e");
            TRANSFORMS = boq.getMethod("f");
            SPRITE_NAME = bmi.getMethod("i");
            FRAME = bmi.getMethod("a", int.class);
            WIDTH = bmi.getMethod("c");
            HEIGHT = bmi.getMethod("d");
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private ItemModels() {
    }

    public static void setIndex(SpriteIndex next) {
        index = next;
        MODELS.clear();
        OURS.clear();
    }

    public static Object replacement(Object stack, Object model) {
        if (!CitManager.active() || index == null || stack == null || model == null || OURS.contains(model)) {
            return null;
        }
        try {
            StackView view = new StackView(stack);
            if (!CitManager.mayMatch(view.name(), view.id())) {
                return null;
            }
            if (((Boolean) BUILT_IN.invoke(model)).booleanValue() || ((Boolean) GUI_3D.invoke(model)).booleanValue()) {
                return null;
            }
            CitManager.Rule rule = CitManager.find(view);
            if (rule == null) {
                return null;
            }
            String original = SpriteIndex.shortName((String) SPRITE_NAME.invoke(PARTICLE.invoke(model)));
            List<String> layers = new ArrayList<String>();
            List<Integer> tints = new ArrayList<Integer>();
            String overlay = rule.alternate("potion_overlay");
            String key = original.substring(original.lastIndexOf('/') + 1);
            if ("potion_overlay".equals(key)) {
                if (overlay != null) {
                    layers.add(overlay);
                    tints.add(Integer.valueOf(0));
                }
                String bottle = rule.alternate((view.damage() & 16384) != 0 ? "potion_bottle_splash" : "potion_bottle_drinkable");
                layers.add(bottle != null ? bottle : rule.textureFor(""));
                tints.add(Integer.valueOf(-1));
            } else {
                String cloth = rule.alternate(key + "_overlay");
                layers.add(rule.textureFor(original));
                tints.add(Integer.valueOf(cloth != null ? 0 : -1));
                if (cloth != null) {
                    layers.add(cloth);
                    tints.add(Integer.valueOf(-1));
                }
            }
            String id = layers + "@" + tints + "@" + System.identityHashCode(model);
            Object cached = MODELS.get(id);
            if (cached == null) {
                if (MODELS.size() > 2000) {
                    setIndex(index);
                }
                cached = build(layers, tints, TRANSFORMS.invoke(model));
                MODELS.put(id, cached == null ? Boolean.FALSE : cached);
                if (cached != null) {
                    OURS.add(cached);
                }
            }
            return cached == Boolean.FALSE ? null : cached;
        } catch (Throwable ex) {
            if (!errorLogged) {
                errorLogged = true;
                OptimizerDebug.log("Custom items error: " + ex);
            }
            return null;
        }
    }

    private static Object build(List<String> layers, List<Integer> tints, Object transforms) throws Exception {
        List<Object> quads = new ArrayList<Object>();
        Object particle = null;
        for (int i = 0; i < layers.size(); i++) {
            SpriteIndex.Entry e = layers.get(i) == null ? null : index.get(layers.get(i));
            if (e == null) {
                continue;
            }
            particle = e.sprite;
            layer(quads, e, tints.get(i).intValue());
        }
        if (particle == null) {
            return null;
        }
        List<List<Object>> faces = new ArrayList<List<Object>>();
        for (int i = 0; i < 6; i++) {
            faces.add(Collections.emptyList());
        }
        return MODEL.newInstance(quads, faces, Boolean.TRUE, Boolean.FALSE, particle, transforms);
    }

    private static void layer(List<Object> out, SpriteIndex.Entry e, int tint) throws Exception {
        int w = ((Integer) WIDTH.invoke(e.sprite)).intValue();
        int h = ((Integer) HEIGHT.invoke(e.sprite)).intValue();
        int[] px = ((int[][]) FRAME.invoke(e.sprite, Integer.valueOf(0)))[0];
        float a = 7.5f / 16f;
        float b = 8.5f / 16f;
        quad(out, e, tint, 3, new float[]{0, 1, b, 0, 0, 0, 0, b, 0, 1, 1, 0, b, 1, 1, 1, 1, b, 1, 0});
        quad(out, e, tint, 2, new float[]{1, 1, a, 1, 0, 1, 0, a, 1, 1, 0, 0, a, 0, 1, 0, 1, a, 0, 0});
        for (int side = 0; side < 4; side++) {
            boolean horizontal = side < 2;
            int lines = horizontal ? h : w;
            int length = horizontal ? w : h;
            for (int line = 0; line < lines; line++) {
                int start = -1;
                for (int k = 0; k <= length; k++) {
                    boolean edge = false;
                    if (k < length) {
                        int x = horizontal ? k : line;
                        int y = horizontal ? line : k;
                        int nx = x + (side == 2 ? -1 : side == 3 ? 1 : 0);
                        int ny = y + (side == 0 ? -1 : side == 1 ? 1 : 0);
                        edge = solid(px, w, h, x, y) && !solid(px, w, h, nx, ny);
                    }
                    if (edge && start < 0) {
                        start = k;
                    } else if (!edge && start >= 0) {
                        edgeQuad(out, e, tint, side, line, start, k, w, h, a, b);
                        start = -1;
                    }
                }
            }
        }
    }

    private static boolean solid(int[] px, int w, int h, int x, int y) {
        return x >= 0 && y >= 0 && x < w && y < h && (px[y * w + x] >>> 24) > 25;
    }

    private static void edgeQuad(List<Object> out, SpriteIndex.Entry e, int tint, int side, int line, int from, int to, int w, int h, float a, float b) throws Exception {
        if (side < 2) {
            float x0 = (float) from / w;
            float x1 = (float) to / w;
            float v = (line + 0.5f) / h;
            float y = 1f - (float) (side == 0 ? line : line + 1) / h;
            if (side == 0) {
                quad(out, e, tint, 1, new float[]{x0, y, a, x0, v, x0, y, b, x0, v, x1, y, b, x1, v, x1, y, a, x1, v});
            } else {
                quad(out, e, tint, 0, new float[]{x0, y, b, x0, v, x0, y, a, x0, v, x1, y, a, x1, v, x1, y, b, x1, v});
            }
            return;
        }
        float v0 = (float) from / h;
        float v1 = (float) to / h;
        float u = (line + 0.5f) / w;
        float x = (float) (side == 2 ? line : line + 1) / w;
        if (side == 2) {
            quad(out, e, tint, 4, new float[]{x, 1 - v0, a, u, v0, x, 1 - v1, a, u, v1, x, 1 - v1, b, u, v1, x, 1 - v0, b, u, v0});
        } else {
            quad(out, e, tint, 5, new float[]{x, 1 - v0, b, u, v0, x, 1 - v1, b, u, v1, x, 1 - v1, a, u, v1, x, 1 - v0, a, u, v0});
        }
    }

    private static void quad(List<Object> out, SpriteIndex.Entry e, int tint, int face, float[] p) throws Exception {
        int[] d = new int[28];
        for (int i = 0; i < 4; i++) {
            for (int k = 0; k < 3; k++) {
                d[i * 7 + k] = Float.floatToRawIntBits(p[i * 5 + k]);
            }
            d[i * 7 + 3] = -1;
            d[i * 7 + 4] = Float.floatToRawIntBits(e.minU + (e.maxU - e.minU) * p[i * 5 + 3]);
            d[i * 7 + 5] = Float.floatToRawIntBits(e.minV + (e.maxV - e.minV) * p[i * 5 + 4]);
        }
        out.add(QUAD.newInstance(d, Integer.valueOf(tint), FACES[face]));
    }
}