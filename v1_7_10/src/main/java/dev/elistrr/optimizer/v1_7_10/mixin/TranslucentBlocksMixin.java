package dev.elistrr.optimizer.v1_7_10.mixin;

import dev.elistrr.optimizer.OptimizerConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = {"alp", "anq", "anr"}, remap = false)
public abstract class TranslucentBlocksMixin {
    @Inject(method = "w()I", at = @At("HEAD"), cancellable = true, remap = false)
    private void optFastTranslucent(CallbackInfoReturnable<Integer> cir) {
        if (OptimizerConfig.get().translucentBlocks == 1) {
            cir.setReturnValue(Integer.valueOf(0));
        }
    }
}