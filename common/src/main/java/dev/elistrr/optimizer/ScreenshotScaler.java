package dev.elistrr.optimizer;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;

public final class ScreenshotScaler {
    private ScreenshotScaler() {
    }

    public static void maybeScaleLatest(File gameDir, int scale) {
        if (scale <= 1 || gameDir == null) {
            return;
        }
        int mult = Math.min(4, scale);
        File dir = new File(gameDir, "screenshots");
        if (!dir.isDirectory()) {
            return;
        }
        File[] files = dir.listFiles();
        if (files == null) {
            return;
        }
        File newest = null;
        long newestTime = 0L;
        for (File f : files) {
            if (f.isFile() && f.getName().toLowerCase().endsWith(".png") && f.lastModified() >= newestTime) {
                newestTime = f.lastModified();
                newest = f;
            }
        }
        if (newest == null || System.currentTimeMillis() - newestTime > 5000L) {
            return;
        }
        try {
            BufferedImage src = ImageIO.read(newest);
            if (src == null) {
                return;
            }
            int nw = src.getWidth() * mult;
            int nh = src.getHeight() * mult;
            int maxDim = 7680;
            if (nw > maxDim || nh > maxDim) {
                return;
            }
            BufferedImage out = new BufferedImage(nw, nh, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = out.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(src, 0, 0, nw, nh, null);
            g.dispose();
            ImageIO.write(out, "png", newest);
            OptimizerDebug.log("Screenshot scaled " + mult + "x -> " + nw + "x" + nh + " file=" + newest.getName());
        } catch (Throwable ex) {
            OptimizerDebug.log("Screenshot scale error: " + ex);
        }
    }
}