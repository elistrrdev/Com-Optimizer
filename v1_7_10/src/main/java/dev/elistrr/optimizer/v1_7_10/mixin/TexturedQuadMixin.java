package dev.elistrr.optimizer.v1_7_10.mixin;

import dev.elistrr.optimizer.ModelBatch;
import dev.elistrr.optimizer.v1_7_10.ModelDraw;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "bhv", remap = false)
public abstract class TexturedQuadMixin {
    @Redirect(method = "a(Lbmh;F)V", at = @At(value = "INVOKE", target = "Lbmh;b()V"), remap = false)
    private void optBeginQuad(@Coerce Object tessellator) throws Throwable {
        if (!ModelBatch.open) {
            ModelDraw.begin(tessellator);
        }
    }

    @Redirect(method = "a(Lbmh;F)V", at = @At(value = "INVOKE", target = "Lbmh;a()I"), remap = false)
    private int optDrawQuad(@Coerce Object tessellator) throws Throwable {
        return ModelBatch.open ? 0 : ModelDraw.draw(tessellator);
    }
}