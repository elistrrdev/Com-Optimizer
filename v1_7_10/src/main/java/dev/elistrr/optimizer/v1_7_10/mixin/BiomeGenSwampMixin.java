package dev.elistrr.optimizer.v1_7_10.mixin;

import dev.elistrr.optimizer.OptimizerConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "aiv", remap = false)
public abstract class BiomeGenSwampMixin {
    @Inject(method = "b(III)I", at = @At("HEAD"), cancellable = true, remap = false)
    private void optSwampGrass(int x, int y, int z, CallbackInfoReturnable<Integer> cir) {
        if (!OptimizerConfig.get().swampColors) {
            cir.setReturnValue(Integer.valueOf(0x8DB360));
        }
    }

    @Inject(method = "c(III)I", at = @At("HEAD"), cancellable = true, remap = false)
    private void optSwampFoliage(int x, int y, int z, CallbackInfoReturnable<Integer> cir) {
        if (!OptimizerConfig.get().swampColors) {
            cir.setReturnValue(Integer.valueOf(0x6BA941));
        }
    }
}