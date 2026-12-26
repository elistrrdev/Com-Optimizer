package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.CustomFontsManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;

@Mixin(targets = "avn", remap = false)
public abstract class FontRendererMixin {
    private static Field fCharWidth;

    @Inject(method = "a(Lbni;)V", at = @At("RETURN"), remap = false)
    private void optApplyCustomFontWidths(@Coerce Object rm, CallbackInfo ci) {
        try {
            if (fCharWidth == null) {
                fCharWidth = Class.forName("avn").getDeclaredField("d");
                fCharWidth.setAccessible(true);
            }
            int[] widths = (int[]) fCharWidth.get(this);
            CustomFontsManager.applyToWidths(widths);
        } catch (Throwable ignored) {
        }
    }
}