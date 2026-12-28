package dev.elistrr.optimizer.v1_7_10.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(targets = "blo", remap = false)
public abstract class WorldRendererMixin {
    @ModifyConstant(method = "b(I)V", constant = @Constant(floatValue = 1.000001f), remap = false)
    private float optChunkOverlap(float scale) {
        return 1.00004f;
    }
}