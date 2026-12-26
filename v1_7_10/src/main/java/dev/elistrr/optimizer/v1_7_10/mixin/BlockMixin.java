package dev.elistrr.optimizer.v1_7_10.mixin;

import dev.elistrr.optimizer.OptimizerConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "aji", remap = false)
public abstract class BlockMixin {
    @Inject(method = "I()F", at = @At("RETURN"), cancellable = true, remap = false)
    private void optSmoothLightingLevel(CallbackInfoReturnable<Float> cir) {
        float level = OptimizerConfig.get().smoothLightingLevel;
        if (level <= 0.01f || level >= 0.99f) {
            return;
        }
        float orig = cir.getReturnValue().floatValue();
        if (orig < 0.99f) {
            cir.setReturnValue(Float.valueOf(1.0f + (orig - 1.0f) * level));
        }
    }
}