package dev.elistrr.optimizer.v1_7_10.mixin;

import dev.elistrr.optimizer.v1_7_10.ItemIcons;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "add", remap = false)
public abstract class ItemStackMixin {
    @Inject(method = "c()Lrf;", at = @At("RETURN"), cancellable = true, remap = false)
    private void optCustomIcon(CallbackInfoReturnable<Object> cir) {
        Object custom = ItemIcons.replacement(this, cir.getReturnValue());
        if (custom != null) {
            cir.setReturnValue(custom);
        }
    }
}