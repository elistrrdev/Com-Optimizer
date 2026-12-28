package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.v1_8_9.ItemModels;
import java.lang.reflect.Method;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "bjh", remap = false)
public abstract class RenderItemMixin {
    private static Method optRender;

    @Inject(method = "a(Lzx;Lboq;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void optCustomItem(@Coerce Object stack, @Coerce Object model, CallbackInfo ci) {
        Object custom = ItemModels.replacement(stack, model);
        if (custom == null) {
            return;
        }
        try {
            if (optRender == null) {
                optRender = Class.forName("bjh").getMethod("a", Class.forName("zx"), Class.forName("boq"));
            }
            ci.cancel();
            optRender.invoke(this, stack, custom);
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }
}