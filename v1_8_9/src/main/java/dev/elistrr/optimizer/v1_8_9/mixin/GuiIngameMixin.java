package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.ComModBridge;
import dev.elistrr.optimizer.HudCacheState;
import dev.elistrr.optimizer.Lagometer;
import dev.elistrr.optimizer.OptimizerConfig;
import dev.elistrr.optimizer.OptimizerDebug;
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
    private static Field fEntityRenderer;
    private static Method mSetupOverlay;
    private static Method mGetFps;
    private static Method mDrawString;
    private static Method mGetMainFbo;
    private static Method mRenderGameOverlay;
    private static Method mShowCrosshair;
    private static Method mDrawTextured;
    private static Method mGetTexMgr;
    private static Method mBindTex;
    private static Object iconsTex;
    private static Method mFboEnabled;
    private static Constructor<?> cFbo;
    private static Method mFboBind;
    private static Method mFboUnbind;
    private static Method mFboCreate;
    private static Field fFboTex;
    private static Constructor<?> cScaledRes;
    private static Method mSrW;
    private static Method mSrH;
    private static Method mGlEnableBlend;
    private static Method mGlBlendSep;
    private static Method mGlDisableDepth;
    private static Method mGlEnableDepth;
    private static Method mGlDisableAlpha;
    private static Method mGlEnableAlpha;
    private static Method mGlDepthMask;
    private static Method mGlEnableTex;
    private static Method mGlBindTex;
    private static Method mGlColor;
    private static Object hudFbo;
    private static int hudFboW = -1;
    private static int hudFboH = -1;

    private static void ensureInit() throws Exception {
        if (optInit) {
            return;
        }
        Class<?> mcCls = Class.forName("ave");
        Class<?> avoCls = Class.forName("avo");
        Class<?> avpCls = Class.forName("avp");
        Class<?> frCls = Class.forName("avn");
        Class<?> srCls = Class.forName("avr");
        Class<?> fboCls = Class.forName("bfw");
        Class<?> glhCls = Class.forName("bqs");
        Class<?> bflCls = Class.forName("bfl");
        fMc = avoCls.getDeclaredField("j");
        fMc.setAccessible(true);
        fFont = mcCls.getField("k");
        fWorld = mcCls.getField("f");
        fScreen = mcCls.getField("m");
        fDispW = mcCls.getField("d");
        fDispH = mcCls.getField("e");
        fEntityRenderer = mcCls.getField("o");
        mSetupOverlay = Class.forName("bfk").getMethod("j");
        mGetFps = mcCls.getMethod("ai");
        mDrawString = frCls.getMethod("a", String.class, float.class, float.class, int.class);
        mGetMainFbo = mcCls.getMethod("b");
        mRenderGameOverlay = avoCls.getMethod("a", float.class);
        mShowCrosshair = avoCls.getDeclaredMethod("b");
        mShowCrosshair.setAccessible(true);
        mDrawTextured = avpCls.getMethod("b", int.class, int.class, int.class, int.class, int.class, int.class);
        mGetTexMgr = mcCls.getMethod("P");
        mBindTex = Class.forName("bmj").getMethod("a", Class.forName("jy"));
        Field fIcons = avpCls.getDeclaredField("d");
        fIcons.setAccessible(true);
        iconsTex = fIcons.get(null);
        mFboEnabled = glhCls.getMethod("i");
        cFbo = fboCls.getConstructor(int.class, int.class, boolean.class);
        mFboBind = fboCls.getMethod("a", boolean.class);
        mFboUnbind = fboCls.getMethod("e");
        mFboCreate = fboCls.getMethod("a", int.class, int.class);
        fFboTex = fboCls.getField("g");
        cScaledRes = srCls.getConstructor(mcCls);
        mSrW = srCls.getMethod("a");
        mSrH = srCls.getMethod("b");
        mGlEnableBlend = bflCls.getMethod("l");
        mGlBlendSep = bflCls.getMethod("a", int.class, int.class, int.class, int.class);
        mGlDisableDepth = bflCls.getMethod("i");
        mGlEnableDepth = bflCls.getMethod("j");
        mGlDisableAlpha = bflCls.getMethod("c");
        mGlEnableAlpha = bflCls.getMethod("d");
        mGlDepthMask = bflCls.getMethod("a", boolean.class);
        mGlEnableTex = bflCls.getMethod("w");
        mGlBindTex = bflCls.getMethod("i", int.class);
        mGlColor = bflCls.getMethod("c", float.class, float.class, float.class, float.class);
        optInit = true;
    }

    @Inject(method = "b()Z", at = @At("HEAD"), cancellable = true, remap = false)
    private void optSkipCrosshairInCache(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        if (HudCacheState.isRenderingCache()) {
            cir.setReturnValue(Boolean.FALSE);
        }
    }

    @Inject(method = "a(FLavr;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void optVignette(float lightLevel, @Coerce Object scaledRes, CallbackInfo ci) {
        if (OptimizerConfig.get().vignetteMode == 1) {
            ci.cancel();
        }
    }

    @Inject(method = "a(F)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void optHudCache(float partialTicks, CallbackInfo ci) {
        if (HudCacheState.isRenderingCache()) {
            return;
        }
        boolean enabled = ComModBridge.hudCaching() && !OptimizerConfig.get().fastRender;
        HudCacheState.logToggle(enabled);
        if (!enabled) {
            return;
        }
        if (ComModBridge.isComGuiOpen()) {
            HudCacheState.invalidate();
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
                hudFbo = cFbo.newInstance(Integer.valueOf(dw), Integer.valueOf(dh), Boolean.TRUE);
                hudFboW = dw;
                hudFboH = dh;
                HudCacheState.invalidate();
                OptimizerDebug.log("1.8.9 hudCache FBO created " + dw + "x" + dh + " depth=true");
            } else if (hudFboW != dw || hudFboH != dh) {
                mFboCreate.invoke(hudFbo, Integer.valueOf(dw), Integer.valueOf(dh));
                hudFboW = dw;
                hudFboH = dh;
                HudCacheState.invalidate();
                OptimizerDebug.log("1.8.9 hudCache FBO resized " + dw + "x" + dh);
            }
            if (HudCacheState.needsRefresh(dw, dh, world)) {
                HudCacheState.setRenderingCache(true);
                ComModBridge.setSuppressCrosshair(true);
                try {
                    mFboBind.invoke(hudFbo, Boolean.TRUE);
                    HudCacheState.prepareTransparentFboPass();
                    mGlEnableBlend.invoke(null);
                    mGlBlendSep.invoke(null, Integer.valueOf(770), Integer.valueOf(771), Integer.valueOf(1), Integer.valueOf(771));
                    mGlEnableDepth.invoke(null);
                    mGlDepthMask.invoke(null, Boolean.TRUE);
                    mRenderGameOverlay.invoke(this, Float.valueOf(partialTicks));
                    mFboUnbind.invoke(hudFbo);
                    HudCacheState.markRefreshed(dw, dh, world);
                    HudCacheState.recordRefresh(dw, dh);
                } finally {
                    ComModBridge.setSuppressCrosshair(false);
                    mFboBind.invoke(mainFbo, Boolean.TRUE);
                    HudCacheState.setRenderingCache(false);
                }
            } else {
                HudCacheState.recordHit(dw, dh);
            }
            mSetupOverlay.invoke(fEntityRenderer.get(mc));
            Object sr = cScaledRes.newInstance(mc);
            int sw = ((Integer) mSrW.invoke(sr)).intValue();
            int sh = ((Integer) mSrH.invoke(sr)).intValue();
            int texId = fFboTex.getInt(hudFbo);
            mGlEnableTex.invoke(null);
            mGlEnableBlend.invoke(null);
            mGlDisableDepth.invoke(null);
            mGlDisableAlpha.invoke(null);
            mGlDepthMask.invoke(null, Boolean.FALSE);
            mGlBlendSep.invoke(null, Integer.valueOf(1), Integer.valueOf(771), Integer.valueOf(1), Integer.valueOf(771));
            mGlColor.invoke(null, Float.valueOf(1.0f), Float.valueOf(1.0f), Float.valueOf(1.0f), Float.valueOf(1.0f));
            mGlBindTex.invoke(null, Integer.valueOf(texId));
            HudCacheState.drawCachedQuad(texId, sw, sh);
            mGlDepthMask.invoke(null, Boolean.TRUE);
            mGlEnableAlpha.invoke(null);
            mGlEnableDepth.invoke(null);
            org.lwjgl.opengl.GL11.glEnable(org.lwjgl.opengl.GL11.GL_DEPTH_TEST);
            org.lwjgl.opengl.GL11.glDepthFunc(org.lwjgl.opengl.GL11.GL_LEQUAL);
            org.lwjgl.opengl.GL11.glDepthMask(true);
            org.lwjgl.opengl.GL11.glEnable(org.lwjgl.opengl.GL11.GL_CULL_FACE);
            mGlBlendSep.invoke(null, Integer.valueOf(770), Integer.valueOf(771), Integer.valueOf(1), Integer.valueOf(0));
            if (ComModBridge.isCrosshairEnabled()) {
                ComModBridge.renderComCrosshair(sw, sh, dw, dh);
            } else if (((Boolean) mShowCrosshair.invoke(this)).booleanValue()) {
                mBindTex.invoke(mGetTexMgr.invoke(mc), iconsTex);
                mGlEnableBlend.invoke(null);
                mGlBlendSep.invoke(null, Integer.valueOf(775), Integer.valueOf(769), Integer.valueOf(1), Integer.valueOf(0));
                mGlEnableAlpha.invoke(null);
                org.lwjgl.opengl.GL11.glAlphaFunc(org.lwjgl.opengl.GL11.GL_GREATER, 0.1f);
                mGlColor.invoke(null, Float.valueOf(1.0f), Float.valueOf(1.0f), Float.valueOf(1.0f), Float.valueOf(1.0f));
                mDrawTextured.invoke(this, Integer.valueOf(sw / 2 - 7), Integer.valueOf(sh / 2 - 7), Integer.valueOf(0), Integer.valueOf(0), Integer.valueOf(16), Integer.valueOf(16));
                mGlBlendSep.invoke(null, Integer.valueOf(770), Integer.valueOf(771), Integer.valueOf(1), Integer.valueOf(0));
            }
            renderExtras(mc, sh);
            ci.cancel();
        } catch (Throwable ex) {
            ComModBridge.setSuppressCrosshair(false);
            HudCacheState.setRenderingCache(false);
            HudCacheState.logError("1.8.9", ex);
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