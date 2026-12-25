package dev.elistrr.optimizer.v1_7_10.mixin;

import dev.elistrr.optimizer.OptimizerConfig;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "blt", remap = false)
public abstract class EntityRendererMixin {
    @Inject(method = "e(F)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void optRenderRainSnow(float partialTicks, CallbackInfo ci) {
        OptimizerConfig cfg = OptimizerConfig.get();
        if (!cfg.weather || cfg.rainSnowMode == 2) {
            ci.cancel();
        }
    }

    @Inject(method = "a(IF)V", at = @At("RETURN"), remap = false)
    private void optSetupFog(int startCoords, float partialTicks, CallbackInfo ci) {
        OptimizerConfig cfg = OptimizerConfig.get();
        if (cfg.fogMode == 0 && startCoords == 0) {
            GL11.glDisable(GL11.GL_FOG);
        } else if (cfg.fogMode == 1 && startCoords == 0) {
            GL11.glFogi(GL11.GL_FOG_MODE, GL11.GL_LINEAR);
            float start = Math.max(0.2f, Math.min(0.8f, cfg.fogStart));
            GL11.glFogf(GL11.GL_FOG_START, GL11.glGetFloat(GL11.GL_FOG_END) * start);
        }
    }
}