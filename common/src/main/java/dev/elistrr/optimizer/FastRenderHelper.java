package dev.elistrr.optimizer;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

public final class FastRenderHelper {
    private static boolean initialized = false;
    private static boolean lastState = false;

    private FastRenderHelper() {
    }

    public static void syncHints() {
        boolean fast = OptimizerConfig.get().fastRender;
        if (initialized && fast == lastState) {
            return;
        }
        initialized = true;
        lastState = fast;
        try {
            int hint = fast ? GL11.GL_FASTEST : GL11.GL_DONT_CARE;
            GL11.glHint(GL11.GL_FOG_HINT, hint);
            GL11.glHint(GL11.GL_PERSPECTIVE_CORRECTION_HINT, hint);
            GL11.glHint(GL14.GL_GENERATE_MIPMAP_HINT, hint);
            if (fast) {
                GL11.glDisable(GL11.GL_DITHER);
            } else {
                GL11.glEnable(GL11.GL_DITHER);
            }
            OptimizerDebug.log("FastRender hints applied fast=" + fast);
        } catch (Throwable ignored) {
        }
    }
}