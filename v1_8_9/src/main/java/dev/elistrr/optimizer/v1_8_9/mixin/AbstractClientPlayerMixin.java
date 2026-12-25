package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.OptimizerConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "bet", remap = false)
public abstract class AbstractClientPlayerMixin {
    @Inject(method = "o()F", at = @At("HEAD"), cancellable = true, remap = false)
    private void optDynamicFov(CallbackInfoReturnable<Float> cir) {
        if (!OptimizerConfig.get().dynamicFov) {
            cir.setReturnValue(Float.valueOf(1.0f));
        }
    }
}