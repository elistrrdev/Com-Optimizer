package dev.elistrr.optimizer.v1_7_10.mixin;

import dev.elistrr.optimizer.DynamicLights;
import dev.elistrr.optimizer.OptimizerConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "ahb", remap = false)
public abstract class WorldMixin {
    @Inject(method = "J()J", at = @At("HEAD"), cancellable = true, remap = false)
    private void optWorldTime(CallbackInfoReturnable<Long> cir) {
        int mode = OptimizerConfig.get().timeMode;
        if (mode == 1) {
            cir.setReturnValue(Long.valueOf(6000L));
        } else if (mode == 2) {
            cir.setReturnValue(Long.valueOf(18000L));
        }
    }

    @Inject(method = "j(F)F", at = @At("HEAD"), cancellable = true, remap = false)
    private void optRainStrength(float delta, CallbackInfoReturnable<Float> cir) {
        if (!OptimizerConfig.get().weather) {
            cir.setReturnValue(Float.valueOf(0.0f));
        }
    }

    @Inject(method = "h(F)F", at = @At("HEAD"), cancellable = true, remap = false)
    private void optThunderStrength(float delta, CallbackInfoReturnable<Float> cir) {
        if (!OptimizerConfig.get().weather) {
            cir.setReturnValue(Float.valueOf(0.0f));
        }
    }

    @Inject(method = "c(IIII)I", at = @At("RETURN"), cancellable = true, remap = false)
    private void optDynamicLight(int x, int y, int z, int lightValue, CallbackInfoReturnable<Integer> cir) {
        if (OptimizerConfig.get().dynamicLights <= 0) {
            return;
        }
        int orig = cir.getReturnValueI();
        int boosted = DynamicLights.boostPackedLight(orig, x, y, z);
        if (boosted != orig) {
            cir.setReturnValue(Integer.valueOf(boosted));
        }
    }
}