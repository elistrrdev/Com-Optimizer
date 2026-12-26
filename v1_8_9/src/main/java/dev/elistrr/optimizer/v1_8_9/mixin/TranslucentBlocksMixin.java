package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.OptimizerConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = {"ahp", "ajs", "ajt", "ajn"}, remap = false)
public abstract class TranslucentBlocksMixin {
    private static Object layerCutout;

    @Inject(method = "m()Ladf;", at = @At("HEAD"), cancellable = true, remap = false)
    private void optFastTranslucent(CallbackInfoReturnable<Object> cir) {
        if (OptimizerConfig.get().translucentBlocks != 1) {
            return;
        }
        try {
            if (layerCutout == null) {
                layerCutout = Class.forName("adf").getField("c").get(null);
            }
            cir.setReturnValue(layerCutout);
        } catch (Throwable ignored) {
        }
    }
}