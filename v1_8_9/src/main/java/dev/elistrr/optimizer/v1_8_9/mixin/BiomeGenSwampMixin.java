package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.OptimizerConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "aet", remap = false)
public abstract class BiomeGenSwampMixin {
    @Inject(method = "b(Lcj;)I", at = @At("HEAD"), cancellable = true, remap = false)
    private void optSwampGrass(@Coerce Object pos, CallbackInfoReturnable<Integer> cir) {
        if (!OptimizerConfig.get().swampColors) {
            cir.setReturnValue(Integer.valueOf(0x8DB360));
        }
    }

    @Inject(method = "c(Lcj;)I", at = @At("HEAD"), cancellable = true, remap = false)
    private void optSwampFoliage(@Coerce Object pos, CallbackInfoReturnable<Integer> cir) {
        if (!OptimizerConfig.get().swampColors) {
            cir.setReturnValue(Integer.valueOf(0x6BA941));
        }
    }
}