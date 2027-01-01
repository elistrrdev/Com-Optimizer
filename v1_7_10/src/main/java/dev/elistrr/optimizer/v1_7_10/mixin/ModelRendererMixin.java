package dev.elistrr.optimizer.v1_7_10.mixin;

import dev.elistrr.optimizer.ModelBatch;
import dev.elistrr.optimizer.v1_7_10.ModelDraw;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "bix", remap = false)
public abstract class ModelRendererMixin {
    @Inject(
        method = "d(F)V",
        at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glNewList(II)V", shift = At.Shift.AFTER),
        remap = false
    )
    private void optBeginPart(float scale, CallbackInfo ci) throws Throwable {
        ModelDraw.begin();
        ModelBatch.open = true;
    }

    @Inject(
        method = "d(F)V",
        at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glEndList()V", shift = At.Shift.BEFORE),
        remap = false
    )
    private void optDrawPart(float scale, CallbackInfo ci) throws Throwable {
        ModelBatch.open = false;
        ModelDraw.draw();
    }
}