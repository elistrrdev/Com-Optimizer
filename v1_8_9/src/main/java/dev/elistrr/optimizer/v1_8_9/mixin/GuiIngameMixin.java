package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.Lagometer;
import dev.elistrr.optimizer.OptimizerConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

@Mixin(targets = "avo", remap = false)
public abstract class GuiIngameMixin {
    private static boolean optInit = false;
    private static Field fMc;
    private static Field fFont;
    private static Method mGetFps;
    private static Method mDrawString;
    private static Constructor<?> cScaledRes;
    private static Method mSrH;

    private static void ensureInit() throws Exception {
        if (optInit) {
            return;
        }
        Class<?> mcCls = Class.forName("ave");
        Class<?> frCls = Class.forName("avn");
        Class<?> srCls = Class.forName("avr");
        fMc = Class.forName("avo").getDeclaredField("j");
        fMc.setAccessible(true);
        fFont = mcCls.getField("k");
        mGetFps = mcCls.getMethod("ai");
        mDrawString = frCls.getMethod("a", String.class, float.class, float.class, int.class);
        cScaledRes = srCls.getConstructor(mcCls);
        mSrH = srCls.getMethod("b");
        optInit = true;
    }

    @Inject(method = "a(FLavr;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void optVignette(float lightLevel, @Coerce Object scaledRes, CallbackInfo ci) {
        if (OptimizerConfig.get().vignetteMode == 1) {
            ci.cancel();
        }
    }

    @Inject(method = "a(F)V", at = @At("RETURN"), remap = false)
    private void optOverlayExtras(float partialTicks, CallbackInfo ci) {
        OptimizerConfig cfg = OptimizerConfig.get();
        if (!cfg.showFps && !cfg.lagometer) {
            return;
        }
        try {
            ensureInit();
            Object mc = fMc.get(this);
            if (mc == null) {
                return;
            }
            if (cfg.showFps) {
                Object fr = fFont.get(mc);
                if (fr != null) {
                    int fps = ((Integer) mGetFps.invoke(null)).intValue();
                    mDrawString.invoke(fr, fps + " fps", Float.valueOf(4.0f), Float.valueOf(4.0f), Integer.valueOf(0xFFFFFF));
                }
            }
            if (cfg.lagometer) {
                Object sr = cScaledRes.newInstance(mc);
                int sh = ((Integer) mSrH.invoke(sr)).intValue();
                Lagometer.render(sh);
            }
        } catch (Throwable ignored) {
        }
    }
}