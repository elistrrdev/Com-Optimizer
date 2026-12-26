package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.DynamicLights;
import dev.elistrr.optimizer.OptimizerConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Method;

@Mixin(targets = "adm", remap = false)
public abstract class WorldMixin {
    private static boolean optPosInit = false;
    private static Method mGetX;
    private static Method mGetY;
    private static Method mGetZ;

    private static void ensurePosInit(Object pos) throws Exception {
        if (optPosInit) {
            return;
        }
        Class<?> cls = pos.getClass();
        mGetX = cls.getMethod("n");
        mGetY = cls.getMethod("o");
        mGetZ = cls.getMethod("p");
        optPosInit = true;
    }

    @Inject(method = "L()J", at = @At("HEAD"), cancellable = true, remap = false)
    private void optWorldTime(CallbackInfoReturnable<Long> cir) {
        int mode = OptimizerConfig.get().timeMode;
        if (mode == 1) {
            cir.setReturnValue(Long.valueOf(6000L));
        } else if (mode == 2) {
            cir.setReturnValue(Long.valueOf(18000L));
        }
    }

    @Inject(method = "j(F)F", at = @At("HEAD"), cancellable = true, remap = false)
    private void optRainStrength(float delta, CallbackInfoReturnable<Float> cir) {
        if (!OptimizerConfig.get().weather) {
            cir.setReturnValue(Float.valueOf(0.0f));
        }
    }

    @Inject(method = "h(F)F", at = @At("HEAD"), cancellable = true, remap = false)
    private void optThunderStrength(float delta, CallbackInfoReturnable<Float> cir) {
        if (!OptimizerConfig.get().weather) {
            cir.setReturnValue(Float.valueOf(0.0f));
        }
    }

    @Inject(method = "b(Lcj;I)I", at = @At("RETURN"), cancellable = true, remap = false)
    private void optDynamicLight(@Coerce Object pos, int lightValue, CallbackInfoReturnable<Integer> cir) {
        if (OptimizerConfig.get().dynamicLights <= 0 || pos == null) {
            return;
        }
        try {
            ensurePosInit(pos);
            int bx = ((Integer) mGetX.invoke(pos)).intValue();
            int by = ((Integer) mGetY.invoke(pos)).intValue();
            int bz = ((Integer) mGetZ.invoke(pos)).intValue();
            int orig = cir.getReturnValueI();
            int boosted = DynamicLights.boostPackedLight(orig, bx, by, bz);
            if (boosted != orig) {
                cir.setReturnValue(Integer.valueOf(boosted));
            }
        } catch (Throwable ignored) {
        }
    }
}