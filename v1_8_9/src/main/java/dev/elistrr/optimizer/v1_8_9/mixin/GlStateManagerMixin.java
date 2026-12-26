package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.HudCacheState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "bfl", remap = false)
public abstract class GlStateManagerMixin {
    @Inject(method = "b(II)V", at = @At("HEAD"), cancellable = true, remap = false)
    private static void optHudCacheBlendFunc(int srcRgb, int dstRgb, CallbackInfo ci) {
        if (HudCacheState.applyCacheBlend(srcRgb, dstRgb, srcRgb, dstRgb)) {
            ci.cancel();
        }
    }
}