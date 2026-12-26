package dev.elistrr.optimizer.v1_7_10.mixin;

import dev.elistrr.optimizer.OptimizerConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.server.MinecraftServer", remap = false)
public abstract class MinecraftServerMixin {
    @ModifyConstant(method = "u()V", constant = @Constant(intValue = 900), remap = false)
    private int optAutosaveInterval(int original) {
        int mins = Math.max(1, OptimizerConfig.get().autosaveMinutes);
        return mins * 1200;
    }

    @Inject(method = "u()V", at = @At("RETURN"), remap = false)
    private void optSmoothWorld(CallbackInfo ci) {
        if (OptimizerConfig.get().smoothWorld) {
            Thread.yield();
        }
    }
}