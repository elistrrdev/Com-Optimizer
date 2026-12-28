package dev.elistrr.optimizer.v1_8_9;

import dev.elistrr.optimizer.BetterGrass;
import dev.elistrr.optimizer.CtmManager;
import dev.elistrr.optimizer.NaturalTexturesManager;
import dev.elistrr.optimizer.OptimizerConfig;
import dev.elistrr.optimizer.OptimizerDebug;
import dev.elistrr.optimizer.SpriteIndex;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

public final class BlockQuads {
    private static final class Done extends ArrayList<Object> {
        private static final long serialVersionUID = 1L;
    }

    private static final class State {
        final SpriteIndex index;
        final ConcurrentHashMap<Object, SpriteIndex.Entry> cache = new ConcurrentHashMap<Object, SpriteIndex.Entry>();

        State(SpriteIndex index) {
            this.index = index;
        }
    }

    private static final int[] SOUTH_RIGHT = {1, 0, 0};
    private static final int[] SOUTH_DOWN = {0, -1, 0};
    private static final SpriteIndex.Entry NONE = new SpriteIndex.Entry(null, "", 0, 0, 0, 0);
    private static volatile State state;
    private static volatile boolean errorLogged;
    private static final Constructor<?> QUAD;
    private static final Method DATA;
    private static final Method TINT;
    private static final Method FACE;
    private static final Method POS_X;
    private static final Method POS_Y;
    private static final Method POS_Z;

    static {
        try {
            Class<?> bgg = Class.forName("bgg");
            Class<?> df = Class.forName("df");
            QUAD = bgg.getConstructor(int[].class, int.class, Class.forName("cq"));
            DATA = bgg.getMethod("a");
            TINT = bgg.getMethod("c");
            FACE = bgg.getMethod("d");
            POS_X = df.getMethod("n");
            POS_Y = df.getMethod("o");
            POS_Z = df.getMethod("p");
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private BlockQuads() {
    }

    public static void setIndex(SpriteIndex index) {
        state = new State(index);
    }

    public static List<?> transform(List<?> quads, Object world, Object pos) {
        State st = state;
        if (st == null || quads == null || quads.isEmpty() || quads instanceof Done) {
            return quads;
        }
        OptimizerConfig cfg = OptimizerConfig.get();
        boolean ctm = CtmManager.active();
        if (!ctm && !cfg.naturalTextures && cfg.betterGrass == 0) {
            return quads;
        }
        try {
            return apply(st, quads, world, pos, ctm, cfg);
        } catch (Throwable ex) {
            if (!errorLogged) {
                errorLogged = true;
                OptimizerDebug.log("BlockQuads error: " + ex);
            }
            return quads;
        }
    }

    private static SpriteIndex.Entry spriteOf(State st, Object quad, int[] d) {
        SpriteIndex.Entry e = st.cache.get(quad);
        if (e == null) {
            int s = d.length / 4;
            float u = 0;
            float v = 0;
            for (int i = 0; i < 4; i++) {
                u += Float.intBitsToFloat(d[i * s + 4]) * 0.25f;
                v += Float.intBitsToFloat(d[i * s + 5]) * 0.25f;
            }
            e = st.index.find(u, v);
            if (e == null) {
                e = NONE;
            }
            if (st.cache.size() > 50000) {
                st.cache.clear();
            }
            st.cache.put(quad, e);
        }
        return e;
    }

    private static List<?> apply(State st, List<?> quads, Object world, Object pos, boolean ctm, OptimizerConfig cfg) throws Exception {
        WorldView view = null;
        int x = 0;
        int y = 0;
        int z = 0;
        Done out = null;
        for (int i = 0; i < quads.size(); i++) {
            Object quad = quads.get(i);
            int[] d = (int[]) DATA.invoke(quad);
            SpriteIndex.Entry from = d.length < 28 ? NONE : spriteOf(st, quad, d);
            Object result = quad;
            if (from != NONE) {
                if (view == null) {
                    view = new WorldView(world);
                    x = ((Integer) POS_X.invoke(pos)).intValue();
                    y = ((Integer) POS_Y.invoke(pos)).intValue();
                    z = ((Integer) POS_Z.invoke(pos)).intValue();
                }
                int face = ((Enum<?>) FACE.invoke(quad)).ordinal();
                result = change(st, quad, d, from, view, x, y, z, face, ctm, cfg);
            }
            if (result != quad && out == null) {
                out = new Done();
                for (int j = 0; j < i; j++) {
                    out.add(quads.get(j));
                }
            }
            if (out != null && result != null) {
                out.add(result);
            }
        }
        return out == null ? quads : out;
    }

    private static Object change(State st, Object quad, int[] d, SpriteIndex.Entry from, WorldView view, int x, int y, int z, int face, boolean ctm, OptimizerConfig cfg) throws Exception {
        int tint = ((Integer) TINT.invoke(quad)).intValue();
        SpriteIndex.Entry to = from;
        if (cfg.betterGrass > 0 && face >= 2) {
            if (BetterGrass.isOverlay(from.tile)) {
                if (BetterGrass.applies("grass_side", view, x, y, z, face)) {
                    return null;
                }
            } else {
                String top = BetterGrass.topFor(from.tile);
                if (top != null && BetterGrass.applies(from.tile, view, x, y, z, face)) {
                    SpriteIndex.Entry t = st.index.get("blocks/" + top);
                    if (t != null) {
                        to = t;
                        tint = "grass_top".equals(top) ? 0 : -1;
                    }
                }
            }
        }
        if (ctm && face < 2 && hiddenPaneEdge(from.tile, view, x, y, z, face)) {
            return null;
        }
        boolean full = isFull(d, from);
        if (ctm) {
            int[] right = new int[3];
            int[] down = new int[3];
            if (directions(d, right, down)) {
                Object tile = CtmManager.resolve(to.tile, view, x, y, z, face, right, down);
                if (tile != null) {
                    to = (SpriteIndex.Entry) tile;
                }
            }
        }
        int turn = full && to.name.startsWith("blocks/") ? NaturalTexturesManager.getTransform(to.tile, x, y, z, face) : 0;
        if (to == from && turn == 0) {
            return quad;
        }
        int[] c = d.clone();
        if (to != from) {
            int s = c.length / 4;
            float su = (to.maxU - to.minU) / (from.maxU - from.minU);
            float sv = (to.maxV - to.minV) / (from.maxV - from.minV);
            for (int i = 0; i < 4; i++) {
                c[i * s + 4] = Float.floatToRawIntBits(to.minU + (Float.intBitsToFloat(c[i * s + 4]) - from.minU) * su);
                c[i * s + 5] = Float.floatToRawIntBits(to.minV + (Float.intBitsToFloat(c[i * s + 5]) - from.minV) * sv);
            }
        }
        NaturalTexturesManager.applyUvToQuad(c, turn);
        return QUAD.newInstance(c, Integer.valueOf(tint), FACE.invoke(quad));
    }

    private static boolean hiddenPaneEdge(String tile, WorldView view, int x, int y, int z, int face) {
        if (!tile.startsWith("glass_pane_top")) {
            return false;
        }
        int other = face == 0 ? y - 1 : y + 1;
        if (!view.state(x, y, z).equals(view.state(x, other, z))) {
            return false;
        }
        if (view.block(x - 1, y, z) != view.block(x - 1, other, z) || view.block(x + 1, y, z) != view.block(x + 1, other, z)
            || view.block(x, y, z - 1) != view.block(x, other, z - 1) || view.block(x, y, z + 1) != view.block(x, other, z + 1)) {
            return false;
        }
        return CtmManager.resolve("glass" + tile.substring(14), view, x, y, z, 3, SOUTH_RIGHT, SOUTH_DOWN) != null;
    }

    private static boolean isFull(int[] d, SpriteIndex.Entry e) {
        int s = d.length / 4;
        float u0 = 1;
        float u1 = 0;
        float v0 = 1;
        float v1 = 0;
        for (int i = 0; i < 4; i++) {
            float u = Float.intBitsToFloat(d[i * s + 4]);
            float v = Float.intBitsToFloat(d[i * s + 5]);
            u0 = Math.min(u0, u);
            u1 = Math.max(u1, u);
            v0 = Math.min(v0, v);
            v1 = Math.max(v1, v);
        }
        return u1 - u0 > (e.maxU - e.minU) * 0.97f && v1 - v0 > (e.maxV - e.minV) * 0.97f;
    }

    static boolean directions(int[] d, int[] right, int[] down) {
        int s = d.length / 4;
        float[] r = new float[3];
        float[] w = new float[3];
        for (int i = 0; i < 4; i++) {
            int a = i * s;
            int b = ((i + 1) & 3) * s;
            float du = Float.intBitsToFloat(d[b + 4]) - Float.intBitsToFloat(d[a + 4]);
            float dv = Float.intBitsToFloat(d[b + 5]) - Float.intBitsToFloat(d[a + 5]);
            float[] target = Math.abs(du) > Math.abs(dv) ? r : w;
            float sign = Math.signum(target == r ? du : dv);
            for (int k = 0; k < 3; k++) {
                target[k] += sign * (Float.intBitsToFloat(d[b + k]) - Float.intBitsToFloat(d[a + k]));
            }
        }
        return snap(r, right) && snap(w, down);
    }

    private static boolean snap(float[] v, int[] out) {
        int best = 0;
        for (int k = 1; k < 3; k++) {
            if (Math.abs(v[k]) > Math.abs(v[best])) {
                best = k;
            }
        }
        if (Math.abs(v[best]) < 1.0e-4f) {
            return false;
        }
        out[0] = 0;
        out[1] = 0;
        out[2] = 0;
        out[best] = v[best] > 0 ? 1 : -1;
        return true;
    }
}