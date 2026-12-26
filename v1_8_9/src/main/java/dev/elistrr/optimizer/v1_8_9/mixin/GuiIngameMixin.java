package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.ComModBridge;
import dev.elistrr.optimizer.HudCacheState;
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
    private static Field fWorld;
    private static Field fScreen;
    private static Field fDispW;
    private static Field fDispH;
    private static Method mGetFps;
    private static Method mDrawString;
    private static Method mGetMainFbo;
    private static Method mRenderGameOverlay;
    private static Method mFboEnabled;
    private static Constructor<?> cFbo;
    private static Method mFboBind;
    private static Method mFboUnbind;
    private static Method mFboCreate;
    private static Field fFboTex;
    private static Constructor<?> cScaledRes;
    private static Method mSrW;
    private static Method mSrH;
    private static Object hudFbo;
    private static int hudFboW = -1;
    private static int hudFboH = -1;

    private static void ensureInit() throws Exception {
        if (optInit) {
            return;
        }
        Class<?> mcCls = Class.forName("ave");
        Class<?> frCls = Class.forName("avn");
        Class<?> srCls = Class.forName("avr");
        Class<?> fboCls = Class.forName("bfw");
        Class<?> glhCls = Class.forName("bqs");
        fMc = Class.forName("avo").getDeclaredField("j");
        fMc.setAccessible(true);
        fFont = mcCls.getField("k");
        fWorld = mcCls.getField("f");
        fScreen = mcCls.getField("m");
        fDispW = mcCls.getField("d");
        fDispH = mcCls.getField("e");
        mGetFps = mcCls.getMethod("ai");
        mDrawString = frCls.getMethod("a", String.class, float.class, float.class, int.class);
        mGetMainFbo = mcCls.getMethod("b");
        mRenderGameOverlay = Class.forName("avo").getMethod("a", float.class);
        mFboEnabled = glhCls.getMethod("i");
        cFbo = fboCls.getConstructor(int.class, int.class, boolean.class);
        mFboBind = fboCls.getMethod("a", boolean.class);
        mFboUnbind = fboCls.getMethod("e");
        mFboCreate = fboCls.getMethod("a", int.class, int.class);
        fFboTex = fboCls.getField("g");
        cScaledRes = srCls.getConstructor(mcCls);
        mSrW = srCls.getMethod("a");
        mSrH = srCls.getMethod("b");
        optInit = true;
    }

    @Inject(method = "a(FLavr;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void optVignette(float lightLevel, @Coerce Object scaledRes, CallbackInfo ci) {
        if (OptimizerConfig.get().vignetteMode == 1) {
            ci.cancel();
        }
    }

    @Inject(method = "a(F)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void optHudCache(float partialTicks, CallbackInfo ci) {
        if (HudCacheState.isRenderingCache() || !ComModBridge.hudCaching() || OptimizerConfig.get().fastRender) {
            return;
        }
        try {
            ensureInit();
            Object mc = fMc.get(this);
            if (mc == null || fScreen.get(mc) != null || fWorld.get(mc) == null) {
                return;
            }
            if (!((Boolean) mFboEnabled.invoke(null)).booleanValue()) {
                return;
            }
            int dw = fDispW.getInt(mc);
            int dh = fDispH.getInt(mc);
            if (dw <= 0 || dh <= 0) {
                return;
            }
            Object mainFbo = mGetMainFbo.invoke(mc);
            if (mainFbo == null) {
                return;
            }
            Object world = fWorld.get(mc);
            if (hudFbo == null) {
                hudFbo = cFbo.newInstance(Integer.valueOf(dw), Integer.valueOf(dh), Boolean.FALSE);
                hudFboW = dw;
                hudFboH = dh;
                HudCacheState.invalidate();
            } else if (hudFboW != dw || hudFboH != dh) {
                mFboCreate.invoke(hudFbo, Integer.valueOf(dw), Integer.valueOf(dh));
                hudFboW = dw;
                hudFboH = dh;
                HudCacheState.invalidate();
            }
            if (HudCacheState.needsRefresh(dw, dh, world)) {
                HudCacheState.setRenderingCache(true);
                try {
                    mFboBind.invoke(hudFbo, Boolean.TRUE);
                    HudCacheState.prepareTransparentFboPass();
                    mRenderGameOverlay.invoke(this, Float.valueOf(partialTicks));
                    mFboUnbind.invoke(hudFbo);
                    HudCacheState.markRefreshed(dw, dh, world);
                } finally {
                    mFboBind.invoke(mainFbo, Boolean.TRUE);
                    HudCacheState.setRenderingCache(false);
                }
            }
            Object sr = cScaledRes.newInstance(mc);
            int sw = ((Integer) mSrW.invoke(sr)).intValue();
            int sh = ((Integer) mSrH.invoke(sr)).intValue();
            int texId = fFboTex.getInt(hudFbo);
            HudCacheState.drawCachedQuad(texId, sw, sh);
            renderExtras(mc, sh);
            ci.cancel();
        } catch (Throwable ignored) {
            HudCacheState.setRenderingCache(false);
        }
    }

    @Inject(method = "a(F)V", at = @At("RETURN"), remap = false)
    private void optOverlayExtras(float partialTicks, CallbackInfo ci) {
        if (HudCacheState.isRenderingCache()) {
            return;
        }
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
            int sh = 0;
            if (cfg.lagometer) {
                Object sr = cScaledRes.newInstance(mc);
                sh = ((Integer) mSrH.invoke(sr)).intValue();
            }
            renderExtras(mc, sh);
        } catch (Throwable ignored) {
        }
    }

    private void renderExtras(Object mc, int sh) throws Exception {
        OptimizerConfig cfg = OptimizerConfig.get();
        if (cfg.showFps) {
            Object fr = fFont.get(mc);
            if (fr != null) {
                int fps = ((Integer) mGetFps.invoke(null)).intValue();
                mDrawString.invoke(fr, fps + " fps", Float.valueOf(4.0f), Float.valueOf(4.0f), Integer.valueOf(0xFFFFFF));
            }
        }
        if (cfg.lagometer && sh > 0) {
            Lagometer.render(sh);
        }
    }
}