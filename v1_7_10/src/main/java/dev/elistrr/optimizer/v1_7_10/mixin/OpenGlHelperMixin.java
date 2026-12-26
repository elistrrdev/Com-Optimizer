package dev.elistrr.optimizer.v1_7_10.mixin;

import dev.elistrr.optimizer.HudCacheState;
import dev.elistrr.optimizer.OptimizerConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "buu", remap = false)
public abstract class OpenGlHelperMixin {
    @Inject(method = "g()Z", at = @At("HEAD"), cancellable = true, remap = false)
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