package dev.elistrr.optimizer.v1_7_10.mixin;

import dev.elistrr.optimizer.FastMath;
import dev.elistrr.optimizer.OptimizerConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "qh", remap = false)
public abstract class MathHelperMixin {
    @Inject(method = "a(F)F", at = @At("HEAD"), cancellable = true, remap = false)
    private static void optSin(float value, CallbackInfoReturnable<Float> cir) {
        if (OptimizerConfig.get().fastMath) {
            cir.setReturnValue(Float.valueOf(FastMath.sin(value)));
        }
    }

    @Inject(method = "b(F)F", at = @At("HEAD"), cancellable = true, remap = false)
    private static void optCos(float value, CallbackInfoReturnable<Float> cir) {
        if (OptimizerConfig.get().fastMath) {
            cir.setReturnValue(Float.valueOf(FastMath.cos(value)));
        }
    }
}