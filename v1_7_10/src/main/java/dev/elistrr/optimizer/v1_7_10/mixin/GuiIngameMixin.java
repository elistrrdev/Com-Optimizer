package dev.elistrr.optimizer.v1_7_10.mixin;

import dev.elistrr.optimizer.Lagometer;
import dev.elistrr.optimizer.OptimizerConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

@Mixin(targets = "bbv", remap = false)
public abstract class GuiIngameMixin {
    private static boolean optInit = false;
    private static Field fMc;
    private static Field fFont;
    private static Field fDebugFps;
    private static Field fDispW;
    private static Field fDispH;
    private static Method mDrawString;
    private static Constructor<?> cScaledRes;
    private static Method mSrH;

    private static void ensureInit() throws Exception {
        if (optInit) {
            return;
        }
        Class<?> mcCls = Class.forName("bao");
        Class<?> frCls = Class.forName("bbu");
        Class<?> srCls = Class.forName("bca");
        fMc = Class.forName("bbv").getDeclaredField("k");
        fMc.setAccessible(true);
        fFont = mcCls.getField("l");
        fDebugFps = mcCls.getDeclaredField("ac");
        fDebugFps.setAccessible(true);
        fDispW = mcCls.getField("d");
        fDispH = mcCls.getField("e");
        mDrawString = frCls.getMethod("a", String.class, int.class, int.class, int.class);
        cScaledRes = srCls.getConstructor(mcCls, int.class, int.class);
        mSrH = srCls.getMethod("b");
        optInit = true;
    }

    @Inject(method = "a(FII)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void optVignette(float lightLevel, int width, int height, CallbackInfo ci) {
        if (OptimizerConfig.get().vignetteMode == 1) {
            ci.cancel();
        }
    }

    @Inject(method = "a(FZII)V", at = @At("RETURN"), remap = false)
    private void optOverlayExtras(float partialTicks, boolean hasScreen, int mouseX, int mouseY, CallbackInfo ci) {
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
                    int fps = fDebugFps.getInt(null);
                    mDrawString.invoke(fr, fps + " fps", Integer.valueOf(4), Integer.valueOf(4), Integer.valueOf(0xFFFFFF));
                }
            }
            if (cfg.lagometer) {
                Object sr = cScaledRes.newInstance(mc, Integer.valueOf(fDispW.getInt(mc)), Integer.valueOf(fDispH.getInt(mc)));
                int sh = ((Integer) mSrH.invoke(sr)).intValue();
                Lagometer.render(sh);
            }
        } catch (Throwable ignored) {
        }
    }
}