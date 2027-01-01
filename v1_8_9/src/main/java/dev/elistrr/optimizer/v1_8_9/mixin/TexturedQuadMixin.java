package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.ModelBatch;
import dev.elistrr.optimizer.v1_8_9.ModelDraw;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "bbs", remap = false)
public abstract class TexturedQuadMixin {
    @Redirect(method = "a(Lbfd;F)V", at = @At(value = "INVOKE", target = "Lbfd;a(ILbmu;)V"), remap = false)
    private void optBeginQuad(@Coerce Object buffer, int mode, @Coerce Object format) throws Throwable {
        if (!ModelBatch.open) {
            ModelDraw.begin(buffer, mode, format);
        }
    }

    @Redirect(method = "a(Lbfd;F)V", at = @At(value = "INVOKE", target = "Lbfx;b()V"), remap = false)
    private void optDrawQuad(@Coerce Object tessellator) throws Throwable {
        if (!ModelBatch.open) {
            ModelDraw.draw(tessellator);
        }
    }
}