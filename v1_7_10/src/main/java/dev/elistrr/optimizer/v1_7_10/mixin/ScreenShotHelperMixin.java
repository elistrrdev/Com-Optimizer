package dev.elistrr.optimizer.v1_7_10.mixin;

import dev.elistrr.optimizer.OptimizerConfig;
import dev.elistrr.optimizer.ScreenshotScaler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.File;

@Mixin(targets = "bbp", remap = false)
public abstract class ScreenShotHelperMixin {
    @Inject(method = "a(Ljava/io/File;Ljava/lang/String;IILbmg;)Lfj;", at = @At("RETURN"), remap = false)
    private static void optScaleScreenshot(File gameDir, String name, int width, int height, @Coerce Object fb, CallbackInfoReturnable<Object> cir) {
        int scale = OptimizerConfig.get().screenshotSize;
        if (scale > 1) {
            ScreenshotScaler.maybeScaleLatest(gameDir, scale);
        }
    }
}