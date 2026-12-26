package dev.elistrr.optimizer.v1_7_10.mixin;

import dev.elistrr.optimizer.CustomFontsManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;

@Mixin(targets = "bbu", remap = false)
public abstract class FontRendererMixin {
    private static Field fCharWidth;

    @Inject(method = "a(Lbqy;)V", at = @At("RETURN"), remap = false)
    private void optApplyCustomFontWidths(@Coerce Object rm, CallbackInfo ci) {
        try {
            if (fCharWidth == null) {
                fCharWidth = Class.forName("bbu").getDeclaredField("d");
                fCharWidth.setAccessible(true);
            }
            int[] widths = (int[]) fCharWidth.get(this);
            CustomFontsManager.applyToWidths(widths);
        } catch (Throwable ignored) {
        }
    }
}