package dev.elistrr.optimizer.v1_7_10.mixin;

import dev.elistrr.optimizer.v1_7_10.ItemIcons;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "yz", remap = false)
public abstract class EntityPlayerMixin {
    @Inject(method = "b(Ladd;I)Lrf;", at = @At("RETURN"), cancellable = true, remap = false)
    private void optCustomIcon(@Coerce Object stack, int pass, CallbackInfoReturnable<Object> cir) {
        Object custom = ItemIcons.replacement(stack, cir.getReturnValue());
        if (custom != null) {
            cir.setReturnValue(custom);
        }
    }
}