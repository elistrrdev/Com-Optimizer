package dev.elistrr.optimizer.v1_7_10.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(targets = "bjb", remap = false)
public abstract class NetHandlerPlayClientMixin {
    @ModifyConstant(method = "a(Lik;)V", constant = @Constant(doubleValue = 0.015625D), remap = false)
    private double optRemoveTeleportYOffset(double original) {
        return 0.0D;
    }
}