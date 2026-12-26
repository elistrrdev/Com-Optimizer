package dev.elistrr.optimizer;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

public final class CustomSkyManager {
    private static final class SkyLayer {
        String source;
        int textureId = -1;
        int texW = 0;
        int texH = 0;
        int startFadeIn = -1;
        int endFadeIn = -1;
        int startFadeOut = -1;
        int endFadeOut = -1;
        int blend = 0;
        boolean rotate = true;
        float speed = 1.0f;
        float axisX = 1.0f;
        float axisY = 0.0f;
        float axisZ = 0.0f;
        int daysLoop = 8;
        boolean[] daysMask = null;
        float transition = 1.0f;
        boolean loaded = false;
        boolean failed = false;
    }

    private static final List<SkyLayer> LAYERS = new ArrayList<SkyLayer>();
    private static final List<Integer> TEXTURES_TO_DELETE = new ArrayList<Integer>();

    private CustomSkyManager() {
    }

    public static synchronized void reload() {
        for (int i = 0; i < LAYERS.size(); i++) {
            int id = LAYERS.get(i).textureId;
            if (id > 0) {
                TEXTURES_TO_DELETE.add(Integer.valueOf(id));
            }
        }
        LAYERS.clear();
        String[] roots = new String[]{
            "assets/minecraft/optifine/sky/world0/",
            "assets/minecraft/mcpatcher/sky/world0/"
        };
        for (int r = 0; r < roots.length; r++) {
            for (int i = 0; i < 64; i++) {
                String path = roots[r] + "sky" + i + ".properties";
                Properties p = PackResourceReader.readProperties(path);
                if (p == null) {
                    if (i > 4) {
                        break;
                    }
                    continue;
                }
                SkyLayer layer = parseLayer(p, roots[r], i);
                if (layer != null) {
                    LAYERS.add(layer);
                }
            }
            if (!LAYERS.isEmpty()) {
                break;
            }
        }
        OptimizerDebug.log("CustomSky reloaded layers=" + LAYERS.size());
    }

    public static synchronized boolean hasLayers() {
        return OptimizerConfig.get().customSky && !LAYERS.isEmpty();
    }

    public static void renderSky(long worldTime, float celestialAngle, float rainStrength) {
        if (!OptimizerConfig.get().customSky) {
            return;
        }
        flushDeletedTextures();
        List<SkyLayer> snapshot;
        synchronized (CustomSkyManager.class) {
            if (LAYERS.isEmpty()) {
                return;
            }
            snapshot = new ArrayList<SkyLayer>(LAYERS);
        }
        int timeOfDay = (int) (worldTime % 24000L);
        if (timeOfDay < 0) {
            timeOfDay += 24000;
        }
        int day = (int) (worldTime / 24000L);
        float clear = Math.max(0.0f, Math.min(1.0f, 1.0f - rainStrength));
        if (clear <= 0.001f) {
            return;
        }
        for (int i = 0; i < snapshot.size(); i++) {
            SkyLayer l = snapshot.get(i);
            if (!isDayAllowed(l, day)) {
                continue;
            }
            float alpha = computeFade(l, timeOfDay) * clear * l.transition;
            if (alpha <= 0.004f) {
                continue;
            }
            if (!l.loaded && !l.failed) {
                loadTexture(l);
            }
            if (l.textureId <= 0) {
                continue;
            }
            drawSkyBox(l, alpha, celestialAngle);
        }
    }

    private static SkyLayer parseLayer(Properties p, String root, int index) {
        SkyLayer l = new SkyLayer();
        String src = p.getProperty("source", "sky" + index + ".png").trim();
        if (src.startsWith("./")) {
            src = root + src.substring(2);
        } else if (!src.contains("/") && !src.startsWith("assets/")) {
            src = root + src;
        } else {
            src = PackResourceReader.normalize(src);
        }
        l.source = src;
        l.startFadeIn = parseTime(p.getProperty("startFadeIn"));
        l.endFadeIn = parseTime(p.getProperty("endFadeIn"));
        l.startFadeOut = parseTime(p.getProperty("startFadeOut"));
        l.endFadeOut = parseTime(p.getProperty("endFadeOut"));
        if (l.startFadeIn >= 0 && l.endFadeIn >= 0 && l.endFadeOut >= 0 && l.startFadeOut < 0) {
            int fadeLen = normalizeTime(l.endFadeIn - l.startFadeIn);
            l.startFadeOut = normalizeTime(l.endFadeOut - fadeLen);
        }
        l.blend = parseBlend(p.getProperty("blend", "add"));
        l.rotate = !"false".equalsIgnoreCase(p.getProperty("rotate", "true").trim());
        try {
            l.speed = Float.parseFloat(p.getProperty("speed", "1.0").trim());
        } catch (NumberFormatException ignored) {
        }
        String axis = p.getProperty("axis");
        if (axis != null) {
            String[] parts = axis.trim().split("\\s+");
            if (parts.length == 3) {
                try {
                    l.axisX = Float.parseFloat(parts[0]);
                    l.axisY = Float.parseFloat(parts[1]);
                    l.axisZ = Float.parseFloat(parts[2]);
                } catch (NumberFormatException ignored) {
                }
            }
        }
        try {
            l.daysLoop = Math.max(1, Integer.parseInt(p.getProperty("daysLoop", "8").trim()));
        } catch (NumberFormatException ignored) {
        }
        String days = p.getProperty("days");
        if (days != null && !days.trim().isEmpty()) {
            l.daysMask = parseDays(days.trim(), l.daysLoop);
        }
        try {
            l.transition = Math.max(0.0f, Math.min(1.0f, Float.parseFloat(p.getProperty("transition", "1.0").trim())));
        } catch (NumberFormatException ignored) {
        }
        return l;
    }

    private static void drawSkyBox(SkyLayer l, float alpha, float celestialAngle) {
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_TEXTURE_BIT | GL11.GL_POLYGON_BIT);
        GL11.glPushMatrix();
        GL11.glDisable(GL11.GL_FOG);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glDepthMask(false);
        applyBlend(l.blend, alpha);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, l.textureId);
        if (l.rotate) {
            float axisLenSq = l.axisX * l.axisX + l.axisY * l.axisY + l.axisZ * l.axisZ;
            if (axisLenSq > 1.0e-6f) {
                float angle = celestialAngle * 360.0f * l.speed;
                GL11.glRotatef(angle, l.axisX, l.axisY, l.axisZ);
            }
        }
        float du = l.texW > 0 ? 0.5f / (float) l.texW : 0.0f;
        float dv = l.texH > 0 ? 0.5f / (float) l.texH : 0.0f;
        float s = 100.0f;
        GL11.glBegin(GL11.GL_QUADS);
        emitTile(0, du, dv, -s, -s, -s, s, -s, -s, s, -s, s, -s, -s, s);
        emitTile(1, du, dv, -s, s, s, s, s, s, s, s, -s, -s, s, -s);
        emitTile(4, du, dv, -s, s, -s, s, s, -s, s, -s, -s, -s, -s, -s);
        emitTile(5, du, dv, s, s, -s, s, s, s, s, -s, s, s, -s, -s);
        emitTile(2, du, dv, s, s, s, -s, s, s, -s, -s, s, s, -s, s);
        emitTile(3, du, dv, -s, s, s, -s, s, -s, -s, -s, -s, -s, -s, s);
        GL11.glEnd();
        GL11.glDepthMask(true);
        GL11.glPopMatrix();
        GL11.glPopAttrib();
    }

    private static void emitTile(int tile, float du, float dv,
                                 float x0, float y0, float z0,
                                 float x1, float y1, float z1,
                                 float x2, float y2, float z2,
                                 float x3, float y3, float z3) {
        float u0 = (tile % 3) / 3.0f + du;
        float v0 = (tile / 3) / 2.0f + dv;
        float u1 = ((tile % 3) + 1) / 3.0f - du;
        float v1 = ((tile / 3) + 1) / 2.0f - dv;
        GL11.glTexCoord2f(u0, v0);
        GL11.glVertex3f(x0, y0, z0);
        GL11.glTexCoord2f(u1, v0);
        GL11.glVertex3f(x1, y1, z1);
        GL11.glTexCoord2f(u1, v1);
        GL11.glVertex3f(x2, y2, z2);
        GL11.glTexCoord2f(u0, v1);
        GL11.glVertex3f(x3, y3, z3);
    }

    private static void applyBlend(int blend, float alpha) {
        switch (blend) {
            case 1:
                GL11.glBlendFunc(GL11.GL_ONE_MINUS_DST_COLOR, GL11.GL_ZERO);
                GL11.glColor4f(alpha, alpha, alpha, 1.0f);
                break;
            case 2:
                GL11.glBlendFunc(GL11.GL_DST_COLOR, GL11.GL_ONE_MINUS_SRC_ALPHA);
                GL11.glColor4f(alpha, alpha, alpha, alpha);
                break;
            case 3:
                GL11.glBlendFunc(GL11.GL_DST_COLOR, GL11.GL_DST_COLOR);
                GL11.glColor4f(alpha, alpha, alpha, 1.0f);
                break;
            case 4:
                GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_COLOR);
                GL11.glColor4f(alpha, alpha, alpha, 1.0f);
                break;
            case 5:
                GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE);
                GL11.glColor4f(alpha, alpha, alpha, 1.0f);
                break;
            case 6:
                GL11.glBlendFunc(GL11.GL_ZERO, GL11.GL_ONE_MINUS_SRC_COLOR);
                GL11.glColor4f(alpha, alpha, alpha, 1.0f);
                break;
            case 7:
                GL11.glDisable(GL11.GL_BLEND);
                GL11.glColor4f(1.0f, 1.0f, 1.0f, 1.0f);
                break;
            case 8:
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
                GL11.glColor4f(1.0f, 1.0f, 1.0f, alpha);
                break;
            default:
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
                GL11.glColor4f(1.0f, 1.0f, 1.0f, alpha);
                break;
        }
    }

    private static void flushDeletedTextures() {
        List<Integer> ids;
        synchronized (CustomSkyManager.class) {
            if (TEXTURES_TO_DELETE.isEmpty()) {
                return;
            }
            ids = new ArrayList<Integer>(TEXTURES_TO_DELETE);
            TEXTURES_TO_DELETE.clear();
        }
        for (int i = 0; i < ids.size(); i++) {
            try {
                GL11.glDeleteTextures(ids.get(i).intValue());
            } catch (Throwable ignored) {
            }
        }
    }

    private static void loadTexture(SkyLayer l) {
        l.loaded = true;
        BufferedImage img = PackResourceReader.readImage(l.source);
        if (img == null) {
            l.failed = true;
            OptimizerDebug.log("CustomSky failed load: " + l.source);
            return;
        }
        int w = img.getWidth();
        int h = img.getHeight();
        int[] pixels = new int[w * h];
        img.getRGB(0, 0, w, h, pixels, 0, w);
        ByteBuffer buf = BufferUtils.createByteBuffer(w * h * 4);
        for (int i = 0; i < pixels.length; i++) {
            int p = pixels[i];
            buf.put((byte) ((p >> 16) & 0xFF));
            buf.put((byte) ((p >> 8) & 0xFF));
            buf.put((byte) (p & 0xFF));
            buf.put((byte) ((p >> 24) & 0xFF));
        }
        buf.flip();
        int id = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, id);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, 0x812F);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, 0x812F);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, w, h, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, buf);
        l.textureId = id;
        l.texW = w;
        l.texH = h;
        OptimizerDebug.log("CustomSky loaded " + l.source + " " + w + "x" + h + " blend=" + l.blend + " rotate=" + l.rotate);
    }

    private static float computeFade(SkyLayer l, int timeOfDay) {
        if (l.startFadeIn < 0 || l.endFadeIn < 0 || l.startFadeOut < 0 || l.endFadeOut < 0) {
            return 1.0f;
        }
        if (between(timeOfDay, l.startFadeIn, l.endFadeIn)) {
            int len = normalizeTime(l.endFadeIn - l.startFadeIn);
            return len <= 0 ? 1.0f : (float) normalizeTime(timeOfDay - l.startFadeIn) / (float) len;
        }
        if (between(timeOfDay, l.endFadeIn, l.startFadeOut)) {
            return 1.0f;
        }
        if (between(timeOfDay, l.startFadeOut, l.endFadeOut)) {
            int len = normalizeTime(l.endFadeOut - l.startFadeOut);
            return len <= 0 ? 0.0f : 1.0f - (float) normalizeTime(timeOfDay - l.startFadeOut) / (float) len;
        }
        return 0.0f;
    }

    private static boolean between(int t, int a, int b) {
        if (a <= b) {
            return t >= a && t <= b;
        }
        return t >= a || t <= b;
    }

    private static boolean isDayAllowed(SkyLayer l, int day) {
        if (l.daysMask == null) {
            return true;
        }
        int idx = ((day % l.daysLoop) + l.daysLoop) % l.daysLoop;
        return idx < l.daysMask.length && l.daysMask[idx];
    }

    private static boolean[] parseDays(String spec, int loop) {
        boolean[] mask = new boolean[loop];
        String[] tokens = spec.split("[\\s,]+");
        for (int i = 0; i < tokens.length; i++) {
            String t = tokens[i];
            int dash = t.indexOf('-');
            try {
                if (dash > 0) {
                    int a = Integer.parseInt(t.substring(0, dash));
                    int b = Integer.parseInt(t.substring(dash + 1));
                    for (int d = Math.max(0, a); d <= Math.min(loop - 1, b); d++) {
                        mask[d] = true;
                    }
                } else {
                    int d = Integer.parseInt(t);
                    if (d >= 0 && d < loop) {
                        mask[d] = true;
                    }
                }
            } catch (NumberFormatException ignored) {
            }
        }
        return mask;
    }

    private static int parseTime(String s) {
        if (s == null) {
            return -1;
        }
        String t = s.trim();
        int colon = t.indexOf(':');
        if (colon < 0) {
            return -1;
        }
        try {
            int hh = Integer.parseInt(t.substring(0, colon));
            int mm = Integer.parseInt(t.substring(colon + 1));
            int ticks = (hh - 6) * 1000 + (int) Math.round(mm * (1000.0 / 60.0));
            return normalizeTime(ticks);
        } catch (NumberFormatException ignored) {
            return -1;
        }
    }

    private static int normalizeTime(int t) {
        int r = t % 24000;
        return r < 0 ? r + 24000 : r;
    }

    private static int parseBlend(String name) {
        if (name == null) {
            return 0;
        }
        String n = name.trim().toLowerCase();
        if ("subtract".equals(n)) return 1;
        if ("multiply".equals(n)) return 2;
        if ("dodge".equals(n)) return 3;
        if ("burn".equals(n)) return 6;
        if ("screen".equals(n)) return 4;
        if ("add".equals(n)) return 5;
        if ("replace".equals(n)) return 7;
        if ("alpha".equals(n)) return 8;
        return 0;
    }
}