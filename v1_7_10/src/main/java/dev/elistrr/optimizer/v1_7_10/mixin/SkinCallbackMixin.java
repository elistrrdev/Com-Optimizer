package dev.elistrr.optimizer.v1_7_10.mixin;

import dev.elistrr.optimizer.v1_7_10.SkinModelTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.awt.image.BufferedImage;
import java.lang.reflect.Field;

@Mixin(targets = "brl", remap = false)
public abstract class SkinCallbackMixin {
    private static Field fLoc;

    private static String getLoc(Object self) {
        try {
            if (fLoc == null) {
                fLoc = Class.forName("brl").getDeclaredField("d");
                fLoc.setAccessible(true);
            }
            Object loc = fLoc.get(self);
            return loc != null ? loc.toString() : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    @Inject(method = "a(Ljava/awt/image/BufferedImage;)Ljava/awt/image/BufferedImage;", at = @At("HEAD"), remap = false)
    private void optBeginSkinParse(BufferedImage img, CallbackInfoReturnable<BufferedImage> cir) {
        SkinModelTracker.beginParse(getLoc(this));
    }

    @Inject(method = "a(Ljava/awt/image/BufferedImage;)Ljava/awt/image/BufferedImage;", at = @At("RETURN"), remap = false)
    private void optEndSkinParse(BufferedImage img, CallbackInfoReturnable<BufferedImage> cir) {
        SkinModelTracker.endParse();
    }
}