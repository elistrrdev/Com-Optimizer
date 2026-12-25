package dev.elistrr.optimizer.v1_7_10.mixin;

import dev.elistrr.optimizer.OptimizerConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

@Mixin(targets = "bbv", remap = false)
public abstract class GuiIngameMixin {
    private static boolean optInit = false;
    private static Field fMc;
    private static Field fFont;
    private static Field fDebugFps;
    private static Method mDrawString;

    private static void ensureInit() throws Exception {
        if (optInit) {
            return;
        }
        Class<?> mcCls = Class.forName("bao");
        Class<?> frCls = Class.forName("bbu");
        fMc = Class.forName("bbv").getDeclaredField("k");
        fMc.setAccessible(true);
        fFont = mcCls.getField("l");
        fDebugFps = mcCls.getDeclaredField("ac");
        fDebugFps.setAccessible(true);
        mDrawString = frCls.getMethod("a", String.class, int.class, int.class, int.class);
        optInit = true;
    }

    @Inject(method = "a(FII)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void optVignette(float lightLevel, int width, int height, CallbackInfo ci) {
        if (OptimizerConfig.get().vignetteMode == 1) {
            ci.cancel();
        }
    }

    @Inject(method = "a(FZII)V", at = @At("RETURN"), remap = false)
    private void optShowFps(float partialTicks, boolean hasScreen, int mouseX, int mouseY, CallbackInfo ci) {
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
            int fps = fDebugFps.getInt(null);
            mDrawString.invoke(fr, fps + " fps", Integer.valueOf(4), Integer.valueOf(4), Integer.valueOf(0xFFFFFF));
        } catch (Throwable ignored) {
        }
    }
}