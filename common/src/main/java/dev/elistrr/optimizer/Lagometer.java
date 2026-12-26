package dev.elistrr.optimizer;

import org.lwjgl.opengl.GL11;

public final class Lagometer {
    private static final int SAMPLES = 240;
    private static final long[] FRAME_NS = new long[SAMPLES];
    private static int index = 0;
    private static long lastFrameNs = 0L;

    private Lagometer() {
    }

    public static void recordFrame() {
        long now = System.nanoTime();
        if (lastFrameNs != 0L) {
            FRAME_NS[index] = now - lastFrameNs;
            index = (index + 1) % SAMPLES;
        }
        lastFrameNs = now;
    }

    public static void render(int screenH) {
        if (!OptimizerConfig.get().lagometer) {
            return;
        }
        int baseX = 2;
        int baseY = screenH - 2;
        int maxH = 60;
        long target60 = 16666666L;
        long target30 = 33333333L;

        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        GL11.glColor4f(0.0f, 0.0f, 0.0f, 0.45f);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(baseX - 1, baseY - maxH - 1);
        GL11.glVertex2f(baseX - 1, baseY + 1);
        GL11.glVertex2f(baseX + SAMPLES + 1, baseY + 1);
        GL11.glVertex2f(baseX + SAMPLES + 1, baseY - maxH - 1);
        GL11.glEnd();

        GL11.glBegin(GL11.GL_LINES);
        for (int i = 0; i < SAMPLES; i++) {
            int pos = (index + i) % SAMPLES;
            long ns = FRAME_NS[pos];
            if (ns <= 0L) {
                continue;
            }
            int h = (int) (ns / 1000000L);
            if (h > maxH) {
                h = maxH;
            }
            if (h < 1) {
                h = 1;
            }
            if (ns < target60) {
                GL11.glColor4f(0.2f, 0.9f, 0.35f, 0.9f);
            } else if (ns < target30) {
                GL11.glColor4f(0.95f, 0.85f, 0.2f, 0.9f);
            } else {
                GL11.glColor4f(0.95f, 0.25f, 0.25f, 0.9f);
            }
            float x = baseX + i + 0.5f;
            GL11.glVertex2f(x, baseY);
            GL11.glVertex2f(x, baseY - h);
        }
        GL11.glColor4f(1.0f, 1.0f, 1.0f, 0.65f);
        GL11.glVertex2f(baseX, baseY - 16.6f);
        GL11.glVertex2f(baseX + SAMPLES, baseY - 16.6f);
        GL11.glVertex2f(baseX, baseY - 33.3f);
        GL11.glVertex2f(baseX + SAMPLES, baseY - 33.3f);
        GL11.glEnd();

        GL11.glPopAttrib();
    }
}