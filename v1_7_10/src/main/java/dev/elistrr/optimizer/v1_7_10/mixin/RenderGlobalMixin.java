package dev.elistrr.optimizer.v1_7_10.mixin;

import dev.elistrr.optimizer.OptimizerConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "bma", remap = false)
public abstract class RenderGlobalMixin {
    @Inject(method = "a(F)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void optRenderSky(float partialTicks, CallbackInfo ci) {
        if (!OptimizerConfig.get().sky) {
            ci.cancel();
        }
    }

    @Inject(method = "b(F)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void optRenderClouds(float partialTicks, CallbackInfo ci) {
        if (OptimizerConfig.get().cloudsMode == 0) {
            ci.cancel();
        }
    }
}