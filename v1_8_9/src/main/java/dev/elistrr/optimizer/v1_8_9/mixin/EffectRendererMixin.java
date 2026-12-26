package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.AnimationFilter;
import dev.elistrr.optimizer.OptimizerConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "bec", remap = false)
public abstract class EffectRendererMixin {
    @Inject(method = "a(IDDDDDD[I)Lbeb;", at = @At("HEAD"), cancellable = true, remap = false)
    private void optFilterParticle(int id, double x, double y, double z, double mx, double my, double mz, int[] params, CallbackInfoReturnable<Object> cir) {
        if (!AnimationFilter.shouldSpawnParticleId(id, OptimizerConfig.get())) {
            cir.setReturnValue(null);
        }
    }
}