package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.HudCacheState;
import dev.elistrr.optimizer.OptimizerConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "bqs", remap = false)
public abstract class OpenGlHelperMixin {
    @Inject(method = "i()Z", at = @At("HEAD"), cancellable = true, remap = false)
    private static void optFastRenderFbo(CallbackInfoReturnable<Boolean> cir) {
        if (OptimizerConfig.get().fastRender) {
            cir.setReturnValue(Boolean.FALSE);
        }
    }

    @Inject(method = "c(IIII)V", at = @At("HEAD"), cancellable = true, remap = false)
    private static void optHudCacheBlend(int srcRgb, int dstRgb, int srcAlpha, int dstAlpha, CallbackInfo ci) {
        if (HudCacheState.applyCacheBlend(srcRgb, dstRgb, srcAlpha, dstAlpha)) {
            ci.cancel();
        }
    }
}