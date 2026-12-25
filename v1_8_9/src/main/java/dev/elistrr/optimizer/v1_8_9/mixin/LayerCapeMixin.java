package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.OptimizerConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "bkp", remap = false)
public abstract class LayerCapeMixin {
    @Inject(method = "a(Lbet;FFFFFFF)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void optRenderCape(@Coerce Object player, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch, float scale, CallbackInfo ci) {
        if (!OptimizerConfig.get().showCapes) {
            ci.cancel();
        }
    }
}