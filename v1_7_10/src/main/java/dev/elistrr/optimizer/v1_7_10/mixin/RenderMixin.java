package dev.elistrr.optimizer.v1_7_10.mixin;

import dev.elistrr.optimizer.OptimizerConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "bno", remap = false)
public abstract class RenderMixin {
    @Inject(method = "b(Lsa;DDDFF)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void optRenderShadow(@Coerce Object entity, double x, double y, double z, float shadowAlpha, float partialTicks, CallbackInfo ci) {
        if (!OptimizerConfig.get().entityShadows) {
            ci.cancel();
        }
    }
}