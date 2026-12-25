package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.OptimizerConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "bmh", remap = false)
public abstract class TextureMapMixin {
    @Inject(method = "d()V", at = @At("HEAD"), cancellable = true, remap = false)
    private void optUpdateAnimations(CallbackInfo ci) {
        OptimizerConfig cfg = OptimizerConfig.get();
        if (!cfg.terrainAnimated && !cfg.texturesAnimated) {
            ci.cancel();
        }
    }
}