package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.OptimizerConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

@Mixin(targets = "avo", remap = false)
public abstract class GuiIngameMixin {
    private static boolean optInit = false;
    private static Field fMc;
    private static Field fFont;
    private static Method mGetFps;
    private static Method mDrawString;

    private static void ensureInit() throws Exception {
        if (optInit) {
            return;
        }
        Class<?> mcCls = Class.forName("ave");
        Class<?> frCls = Class.forName("avn");
        fMc = Class.forName("avo").getDeclaredField("j");
        fMc.setAccessible(true);
        fFont = mcCls.getField("k");
        mGetFps = mcCls.getMethod("ai");
        mDrawString = frCls.getMethod("a", String.class, float.class, float.class, int.class);
        optInit = true;
    }

    @Inject(method = "a(FLavr;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void optVignette(float lightLevel, @Coerce Object scaledRes, CallbackInfo ci) {
        if (OptimizerConfig.get().vignetteMode == 1) {
            ci.cancel();
        }
    }

    @Inject(method = "a(F)V", at = @At("RETURN"), remap = false)
    private void optShowFps(float partialTicks, CallbackInfo ci) {
        if (!OptimizerConfig.get().showFps) {
            return;
        }
        try {
            ensureInit();
            Object mc = fMc.get(this);
            if (mc == null) {
                return;
            }
            Object fr = fFont.get(mc);
            if (fr == null) {
                return;
            }
            int fps = ((Integer) mGetFps.invoke(null)).intValue();
            mDrawString.invoke(fr, fps + " fps", Float.valueOf(4.0f), Float.valueOf(4.0f), Integer.valueOf(0xFFFFFF));
        } catch (Throwable ignored) {
        }
    }
}