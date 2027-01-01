package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.OptimizerConfig;
import dev.elistrr.optimizer.v1_8_9.BlockLight;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "adm", remap = false)
public abstract class WorldMixin {
    @Inject(method = "L()J", at = @At("HEAD"), cancellable = true, remap = false)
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

    @Inject(method = "b(Lcj;I)I", at = @At("RETURN"), cancellable = true, remap = false)
    private void optDynamicLight(@Coerce Object pos, int lightValue, CallbackInfoReturnable<Integer> cir) {
        if (OptimizerConfig.get().dynamicLights <= 0 || pos == null) {
            return;
        }
        int packed = cir.getReturnValueI();
        int boosted = BlockLight.boost(this, pos, packed);
        if (boosted != packed) {
            cir.setReturnValue(Integer.valueOf(boosted));
        }
    }
}