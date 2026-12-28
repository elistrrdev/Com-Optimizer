package dev.elistrr.optimizer.v1_8_9.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(targets = "bht", remap = false)
public abstract class RenderChunkMixin {
    @ModifyConstant(method = "m()V", constant = @Constant(floatValue = 1.000001f), remap = false)
    private float optChunkOverlap(float scale) {
        return 1.00002f;
    }
}