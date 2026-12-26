package dev.elistrr.optimizer.v1_7_10.mixin;

import dev.elistrr.optimizer.OptimizerDebug;
import dev.elistrr.optimizer.v1_7_10.SkinModelTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;

@Mixin(targets = "bmc", remap = false)
public abstract class ImageBufferDownloadMixin {
    private static final int IMG_W = 64;
    private static final int IMG_H = 64;

    private static boolean hasTransparency(int[] data, int x0, int y0, int x1, int y1) {
        for (int x = x0; x < x1; x++) {
            for (int y = y0; y < y1; y++) {
                int argb = data[x + y * IMG_W];
                if (((argb >> 24) & 255) < 128) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void setAreaTransparent(int[] data, int x0, int y0, int x1, int y1) {
        if (hasTransparency(data, x0, y0, x1, y1)) {
            return;
        }
        for (int x = x0; x < x1; x++) {
            for (int y = y0; y < y1; y++) {
                data[x + y * IMG_W] &= 0x00FFFFFF;
            }
        }
    }

    private static void setAreaOpaque(int[] data, int x0, int y0, int x1, int y1) {
        for (int x = x0; x < x1; x++) {
            for (int y = y0; y < y1; y++) {
                data[x + y * IMG_W] |= 0xFF000000;
            }
        }
    }

    @Inject(method = "a(Ljava/awt/image/BufferedImage;)Ljava/awt/image/BufferedImage;", at = @At("HEAD"), cancellable = true, remap = false)
    private void optParseSkin64(BufferedImage src, CallbackInfoReturnable<BufferedImage> cir) {
        if (src == null) {
            cir.setReturnValue(null);
            return;
        }
        int srcW = src.getWidth();
        int srcH = src.getHeight();
        Boolean detectedSlim = null;
        if (srcW == 64 && srcH == 64) {
            int a0 = (src.getRGB(54, 20) >>> 24) & 255;
            int a1 = (src.getRGB(55, 20) >>> 24) & 255;
            int a2 = (src.getRGB(54, 27) >>> 24) & 255;
            int a3 = (src.getRGB(55, 27) >>> 24) & 255;
            if (a0 == 0 && a1 == 0 && a2 == 0 && a3 == 0) {
                detectedSlim = Boolean.TRUE;
            }
        }

        BufferedImage out = new BufferedImage(IMG_W, IMG_H, BufferedImage.TYPE_INT_ARGB);
        Graphics g = out.getGraphics();
        g.drawImage(src, 0, 0, null);
        if (srcH == 32) {
            g.drawImage(out, 24, 48, 20, 52, 4, 16, 8, 20, null);
            g.drawImage(out, 28, 48, 24, 52, 8, 16, 12, 20, null);
            g.drawImage(out, 20, 52, 16, 64, 8, 20, 12, 32, null);
            g.drawImage(out, 24, 52, 20, 64, 4, 20, 8, 32, null);
            g.drawImage(out, 28, 52, 24, 64, 0, 20, 4, 32, null);
            g.drawImage(out, 32, 52, 28, 64, 12, 20, 16, 32, null);
            g.drawImage(out, 40, 48, 36, 52, 44, 16, 48, 20, null);
            g.drawImage(out, 44, 48, 40, 52, 48, 16, 52, 20, null);
            g.drawImage(out, 36, 52, 32, 64, 48, 20, 52, 32, null);
            g.drawImage(out, 40, 52, 36, 64, 44, 20, 48, 32, null);
            g.drawImage(out, 44, 52, 40, 64, 40, 20, 44, 32, null);
            g.drawImage(out, 48, 52, 44, 64, 52, 20, 56, 32, null);
        }
        g.dispose();

        int[] data = ((DataBufferInt) out.getRaster().getDataBuffer()).getData();
        setAreaOpaque(data, 0, 0, 32, 16);
        setAreaTransparent(data, 32, 0, 64, 32);
        setAreaOpaque(data, 0, 16, 64, 32);
        setAreaTransparent(data, 0, 32, 16, 48);
        setAreaTransparent(data, 16, 32, 40, 48);
        setAreaTransparent(data, 40, 32, 56, 48);
        setAreaTransparent(data, 0, 48, 16, 64);
        setAreaOpaque(data, 16, 48, 48, 64);
        setAreaTransparent(data, 48, 48, 64, 64);

        String locStr = SkinModelTracker.currentParseLoc();
        if (locStr != null) {
            SkinModelTracker.setImgResult(locStr, true, detectedSlim);
            OptimizerDebug.log("1.7.10 skin parsed 64x64 src=" + srcW + "x" + srcH + " slimAlpha=" + detectedSlim + " loc=" + locStr);
        }
        cir.setReturnValue(out);
    }
}