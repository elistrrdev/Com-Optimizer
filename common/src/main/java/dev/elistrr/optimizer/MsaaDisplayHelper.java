package dev.elistrr.optimizer;

import org.lwjgl.LWJGLException;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.PixelFormat;

import java.io.File;

public final class MsaaDisplayHelper {
    private static int activeSamples = 0;

    private MsaaDisplayHelper() {
    }

    public static int getActiveSamples() {
        return activeSamples;
    }

    public static void createDisplay(PixelFormat baseFormat, File gameDir) throws LWJGLException {
        if (gameDir != null) {
            OptimizerConfig.get().init(gameDir);
        }
        int requested = OptimizerConfig.get().antialiasing;
        if (requested <= 0) {
            Display.create(baseFormat);
            activeSamples = 0;
            return;
        }
        int[] candidates = new int[]{requested, 8, 4, 2};
        for (int i = 0; i < candidates.length; i++) {
            int s = candidates[i];
            if (s > requested || s <= 0) {
                continue;
            }
            if (i > 0 && s == candidates[i - 1]) {
                continue;
            }
            try {
                Display.create(baseFormat.withSamples(s));
                activeSamples = s;
                try {
                    GL11.glEnable(GL13.GL_MULTISAMPLE);
                } catch (Throwable ignored) {
                }
                OptimizerDebug.log("Antialiasing MSAA=" + s + "x (requested=" + requested + "x)");
                return;
            } catch (LWJGLException ex) {
                OptimizerDebug.log("Antialiasing MSAA=" + s + "x rejected: " + ex.getMessage());
            }
        }
        activeSamples = 0;
        Display.create(baseFormat);
        OptimizerDebug.log("Antialiasing MSAA fallback to 0x");
    }
}