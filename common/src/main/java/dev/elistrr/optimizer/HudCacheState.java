package dev.elistrr.optimizer;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

public final class HudCacheState {
    private static final long REFRESH_INTERVAL_NS = 50000000L;
    private static long lastRefreshNs = 0L;
    private static int cachedW = -1;
    private static int cachedH = -1;
    private static Object cachedWorld = null;
    private static boolean rendering = false;
    private static boolean hasValidFrame = false;

    private HudCacheState() {
    }

    public static boolean isRenderingCache() {
        return rendering;
    }

    public static void setRenderingCache(boolean value) {
        rendering = value;
    }

    public static boolean needsRefresh(int width, int height, Object world) {
        if (!hasValidFrame || width != cachedW || height != cachedH || world != cachedWorld) {
            return true;
        }
        return (System.nanoTime() - lastRefreshNs) >= REFRESH_INTERVAL_NS;
    }

    public static void markRefreshed(int width, int height, Object world) {
        cachedW = width;
        cachedH = height;
        cachedWorld = world;
        lastRefreshNs = System.nanoTime();
        hasValidFrame = true;
    }

    public static void invalidate() {
        hasValidFrame = false;
        cachedW = -1;
        cachedH = -1;
        cachedWorld = null;
    }

    public static void prepareTransparentFboPass() {
        GL11.glClearColor(0.0f, 0.0f, 0.0f, 0.0f);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        GL11.glEnable(GL11.GL_BLEND);
        try {
            GL14.glBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
        } catch (Throwable ignored) {
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        }
    }

    public static void drawCachedQuad(int texId, int scaledW, int scaledH) {
        if (texId <= 0 || scaledW <= 0 || scaledH <= 0) {
            return;
        }
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_TEXTURE_BIT);
        GL11.glPushMatrix();
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glDepthMask(false);
        GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(1.0f, 1.0f, 1.0f, 1.0f);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texId);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glTexCoord2f(0.0f, 1.0f);
        GL11.glVertex2f(0.0f, 0.0f);
        GL11.glTexCoord2f(0.0f, 0.0f);
        GL11.glVertex2f(0.0f, (float) scaledH);
        GL11.glTexCoord2f(1.0f, 0.0f);
        GL11.glVertex2f((float) scaledW, (float) scaledH);
        GL11.glTexCoord2f(1.0f, 1.0f);
        GL11.glVertex2f((float) scaledW, 0.0f);
        GL11.glEnd();
        GL11.glDepthMask(true);
        GL11.glPopMatrix();
        GL11.glPopAttrib();
    }
}