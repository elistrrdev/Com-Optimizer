package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.ComModBridge;
import dev.elistrr.optimizer.OptimizerConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "bfr", remap = false)
public abstract class RenderGlobalMixin {
    @Inject(method = "a(FI)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void optRenderSky(float partialTicks, int pass, CallbackInfo ci) {
        if (!OptimizerConfig.get().sky) {
            ci.cancel();
        }
    }

    @Inject(method = "b(FI)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void optRenderClouds(float partialTicks, int pass, CallbackInfo ci) {
        if (OptimizerConfig.get().cloudsMode == 0) {
            ci.cancel();
        }
    }

    @ModifyVariable(method = "a(J)V", at = @At("HEAD"), argsOnly = true, remap = false)
    private long optChunkBudget(long finishTimeNano) {
        OptimizerConfig cfg = OptimizerConfig.get();
        String lazy = ComModBridge.lazyChunkMode();
        long now = System.nanoTime();
        long budget = finishTimeNano - now;
        if (budget <= 0L) {
            return finishTimeNano;
        }
        long scale = 1L;
        if (lazy != null && !lazy.startsWith("Off")) {
            if ("Ultra".equalsIgnoreCase(lazy)) {
                scale = 6L;
            } else if ("High".equalsIgnoreCase(lazy)) {
                scale = 4L;
            } else if ("Medium".equalsIgnoreCase(lazy)) {
                scale = 3L;
            } else {
                scale = 2L;
            }
        }
        long capped = budget / scale;
        long updatesLimit = Math.max(1L, cfg.chunkUpdates) * 2000000L;
        if (!cfg.dynamicUpdates && capped > updatesLimit) {
            capped = updatesLimit;
        }
        return now + Math.max(250000L, capped);
    }
}