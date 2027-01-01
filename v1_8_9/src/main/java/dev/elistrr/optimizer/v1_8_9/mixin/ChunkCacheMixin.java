package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.OptimizerConfig;
import dev.elistrr.optimizer.v1_8_9.BlockLight;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "adv", remap = false)
public abstract class ChunkCacheMixin {
    @Inject(method = "b(Lcj;I)I", at = @At("RETURN"), cancellable = true, remap = false)
    private void optDynamicLight(@Coerce Object pos, int lightValue, CallbackInfoReturnable<Integer> cir) {
        if (OptimizerConfig.get().dynamicLights <= 0) {
            return;
        }
        int packed = cir.getReturnValueI();
        int boosted = BlockLight.boost(this, pos, packed);
        if (boosted != packed) {
            cir.setReturnValue(Integer.valueOf(boosted));
        }
    }
}