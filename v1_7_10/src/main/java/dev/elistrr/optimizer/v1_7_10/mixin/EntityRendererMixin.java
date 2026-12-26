package dev.elistrr.optimizer.v1_7_10.mixin;

import dev.elistrr.optimizer.OptimizerConfig;
import dev.elistrr.optimizer.OptimizerDebug;
import dev.elistrr.optimizer.v1_7_10.FrameProfiler;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "blt", remap = false)
public abstract class EntityRendererMixin {
    private static int lastLoggedFogMode = -1;
    private static float lastLoggedFogStart = -1.0f;

    @Inject(method = "a(FJ)V", at = @At("HEAD"), remap = false)
    private void optProfileWorldPre(float partialTicks, long finishTimeNano, CallbackInfo ci) {
        FrameProfiler.beginWorld();
    }

    @Inject(method = "a(FJ)V", at = @At("RETURN"), remap = false)
    private void optProfileWorldPost(float partialTicks, long finishTimeNano, CallbackInfo ci) {
        FrameProfiler.endWorld();
    }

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
        if (cfg.clearWater && GL11.glGetInteger(GL11.GL_FOG_MODE) == GL11.GL_EXP) {
            float density = GL11.glGetFloat(GL11.GL_FOG_DENSITY);
            if (density >= 0.045f && density <= 0.11f) {
                GL11.glFogf(GL11.GL_FOG_DENSITY, 0.02f);
            }
        }
        if (startCoords != 0) {
            return;
        }
        if (cfg.fogMode == 0) {
            GL11.glDisable(GL11.GL_FOG);
        } else {
            GL11.glFogi(GL11.GL_FOG_MODE, GL11.GL_LINEAR);
            float end = GL11.glGetFloat(GL11.GL_FOG_END);
            float startFrac = Math.max(0.2f, Math.min(0.8f, cfg.fogStart));
            float start = end * startFrac;
            GL11.glFogf(GL11.GL_FOG_START, start);
            if (cfg.fogMode != lastLoggedFogMode || Math.abs(startFrac - lastLoggedFogStart) > 0.01f) {
                lastLoggedFogMode = cfg.fogMode;
                lastLoggedFogStart = startFrac;
                OptimizerDebug.log("1.7.10 fog applied mode=" + cfg.fogMode + " start=" + start + " end=" + end);
            }
        }
    }
}