package dev.elistrr.optimizer.v1_7_10.mixin;

import dev.elistrr.optimizer.OptimizerConfig;
import dev.elistrr.optimizer.v1_7_10.BlockLight;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "ahr", remap = false)
public abstract class ChunkCacheMixin {
    @Inject(method = "c(IIII)I", at = @At("RETURN"), cancellable = true, remap = false)
    private void optDynamicLight(int x, int y, int z, int lightValue, CallbackInfoReturnable<Integer> cir) {
        if (OptimizerConfig.get().dynamicLights <= 0) {
            return;
        }
        int packed = cir.getReturnValueI();
        int boosted = BlockLight.boost(this, x, y, z, packed);
        if (boosted != packed) {
            cir.setReturnValue(Integer.valueOf(boosted));
        }
    }
}