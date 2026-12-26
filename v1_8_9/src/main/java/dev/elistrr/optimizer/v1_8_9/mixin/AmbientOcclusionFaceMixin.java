package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.OptimizerConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;

@Mixin(targets = "bgf$b", remap = false)
public abstract class AmbientOcclusionFaceMixin {
    private static Field fBright;

    @Inject(method = "a(Ladq;Lafh;Lcj;Lcq;[FLjava/util/BitSet;)V", at = @At("RETURN"), remap = false)
    private void optSmoothLightingLevel(@Coerce Object world, @Coerce Object block, @Coerce Object pos, @Coerce Object face, float[] bounds, @Coerce Object bits, CallbackInfo ci) {
        float level = OptimizerConfig.get().smoothLightingLevel;
        if (level <= 0.01f || level >= 0.99f) {
            return;
        }
        try {
            if (fBright == null) {
                fBright = this.getClass().getDeclaredField("b");
                fBright.setAccessible(true);
            }
            float[] mult = (float[]) fBright.get(this);
            for (int i = 0; i < 4; i++) {
                mult[i] = 1.0f + (mult[i] - 1.0f) * level;
            }
        } catch (Throwable ignored) {
        }
    }
}