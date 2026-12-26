package dev.elistrr.optimizer.v1_7_10.mixin;

import dev.elistrr.optimizer.ComModBridge;
import dev.elistrr.optimizer.HudCacheState;
import dev.elistrr.optimizer.Lagometer;
import dev.elistrr.optimizer.OptimizerConfig;
import dev.elistrr.optimizer.OptimizerDebug;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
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
    private static Field fWorld;
    private static Field fScreen;
    private static Field fDebugFps;
    private static Field fDispW;
    private static Field fDispH;
    private static Field fEntityRenderer;
    private static Method mSetupOverlay;
    private static Method mDrawString;
    private static Method mDrawTextured;
    private static Method mGetTexMgr;
    private static Method mBindTex;
    private static Object iconsTex;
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
        Class<?> mcCls = Class.forName("bao");
        Class<?> frCls = Class.forName("bbu");
        Class<?> srCls = Class.forName("bca");
        Class<?> fboCls = Class.forName("bmg");
        Class<?> glhCls = Class.forName("buu");
        fMc = Class.forName("bbv").getDeclaredField("k");
        fMc.setAccessible(true);
        fFont = mcCls.getField("l");
        fWorld = mcCls.getField("f");
        fScreen = mcCls.getField("n");
        fDebugFps = mcCls.getDeclaredField("ac");
        fDebugFps.setAccessible(true);
        fDispW = mcCls.getField("d");
        fDispH = mcCls.getField("e");
        fEntityRenderer = mcCls.getField("p");
        mSetupOverlay = Class.forName("blt").getMethod("g");
        mDrawString = frCls.getMethod("a", String.class, int.class, int.class, int.class);
        Class<?> bbwCls = Class.forName("bbw");
        mDrawTextured = bbwCls.getMethod("b", int.class, int.class, int.class, int.class, int.class, int.class);
        mGetTexMgr = mcCls.getMethod("P");
        mBindTex = Class.forName("bqf").getMethod("a", Class.forName("bqx"));
        Field fIcons = bbwCls.getDeclaredField("d");
        fIcons.setAccessible(true);
        iconsTex = fIcons.get(null);
        mGetMainFbo = mcCls.getMethod("a");
        mRenderGameOverlay = Class.forName("bbv").getMethod("a", float.class, boolean.class, int.class, int.class);
        mFboEnabled = glhCls.getMethod("g");
        cFbo = fboCls.getConstructor(int.class, int.class, boolean.class);
        mFboBind = fboCls.getMethod("a", boolean.class);
        mFboUnbind = fboCls.getMethod("e");
        mFboCreate = fboCls.getMethod("a", int.class, int.class);
        fFboTex = fboCls.getField("g");
        cScaledRes = srCls.getConstructor(mcCls, int.class, int.class);
        mSrW = srCls.getMethod("a");
        mSrH = srCls.getMethod("b");
        optInit = true;
    }

    @Inject(method = "a(FII)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void optVignette(float lightLevel, int width, int height, CallbackInfo ci) {
        if (OptimizerConfig.get().vignetteMode == 1) {
            ci.cancel();
        }
    }

    @Inject(method = "a(FZII)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void optHudCache(float partialTicks, boolean hasScreen, int mouseX, int mouseY, CallbackInfo ci) {
        if (HudCacheState.isRenderingCache() || hasScreen) {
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
                OptimizerDebug.log("1.7.10 hudCache FBO created " + dw + "x" + dh + " depth=true");
            } else if (hudFboW != dw || hudFboH != dh) {
                mFboCreate.invoke(hudFbo, Integer.valueOf(dw), Integer.valueOf(dh));
                hudFboW = dw;
                hudFboH = dh;
                HudCacheState.invalidate();
                OptimizerDebug.log("1.7.10 hudCache FBO resized " + dw + "x" + dh);
            }
            if (HudCacheState.needsRefresh(dw, dh, world)) {
                HudCacheState.setRenderingCache(true);
                ComModBridge.setSuppressCrosshair(true);
                try {
                    mFboBind.invoke(hudFbo, Boolean.TRUE);
                    HudCacheState.prepareTransparentFboPass();
                    mRenderGameOverlay.invoke(this, Float.valueOf(partialTicks), Boolean.FALSE, Integer.valueOf(mouseX), Integer.valueOf(mouseY));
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
            Object sr = cScaledRes.newInstance(mc, Integer.valueOf(dw), Integer.valueOf(dh));
            int sw = ((Integer) mSrW.invoke(sr)).intValue();
            int sh = ((Integer) mSrH.invoke(sr)).intValue();
            int texId = fFboTex.getInt(hudFbo);
            HudCacheState.drawCachedQuad(texId, sw, sh);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDepthFunc(GL11.GL_LEQUAL);
            GL11.glDepthMask(true);
            GL11.glEnable(GL11.GL_CULL_FACE);
            if (ComModBridge.isCrosshairEnabled()) {
                ComModBridge.renderComCrosshair(sw, sh, dw, dh);
            } else {
                GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_TEXTURE_BIT);
                mBindTex.invoke(mGetTexMgr.invoke(mc), iconsTex);
                GL11.glEnable(GL11.GL_BLEND);
                GL11.glEnable(GL11.GL_ALPHA_TEST);
                GL11.glAlphaFunc(GL11.GL_GREATER, 0.1f);
                GL11.glColor4f(1.0f, 1.0f, 1.0f, 1.0f);
                try {
                    GL14.glBlendFuncSeparate(GL11.GL_ONE_MINUS_DST_COLOR, GL11.GL_ONE_MINUS_SRC_COLOR, GL11.GL_ONE, GL11.GL_ZERO);
                } catch (Throwable ignored) {
                    GL11.glBlendFunc(GL11.GL_ONE_MINUS_DST_COLOR, GL11.GL_ONE_MINUS_SRC_COLOR);
                }
                mDrawTextured.invoke(this, Integer.valueOf(sw / 2 - 7), Integer.valueOf(sh / 2 - 7), Integer.valueOf(0), Integer.valueOf(0), Integer.valueOf(16), Integer.valueOf(16));
                GL11.glPopAttrib();
            }
            renderExtras(mc, sh);
            ci.cancel();
        } catch (Throwable ex) {
            ComModBridge.setSuppressCrosshair(false);
            HudCacheState.setRenderingCache(false);
            HudCacheState.logError("1.7.10", ex);
        }
    }

    @Inject(method = "a(FZII)V", at = @At("RETURN"), remap = false)
    private void optOverlayExtras(float partialTicks, boolean hasScreen, int mouseX, int mouseY, CallbackInfo ci) {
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
                Object sr = cScaledRes.newInstance(mc, Integer.valueOf(fDispW.getInt(mc)), Integer.valueOf(fDispH.getInt(mc)));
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
                int fps = fDebugFps.getInt(null);
                mDrawString.invoke(fr, fps + " fps", Integer.valueOf(4), Integer.valueOf(4), Integer.valueOf(0xFFFFFF));
            }
        }
        if (cfg.lagometer && sh > 0) {
            Lagometer.render(sh);
        }
    }
}