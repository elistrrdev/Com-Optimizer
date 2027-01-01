package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.ChunkRegions;
import dev.elistrr.optimizer.ComModBridge;
import dev.elistrr.optimizer.DynamicLights;
import dev.elistrr.optimizer.EntityCulling;
import dev.elistrr.optimizer.FastRenderHelper;
import dev.elistrr.optimizer.FrameStats;
import dev.elistrr.optimizer.HudCacheState;
import dev.elistrr.optimizer.Lagometer;
import dev.elistrr.optimizer.OptimizerConfig;
import dev.elistrr.optimizer.OptimizerDebug;
import dev.elistrr.optimizer.PackResourceReader;
import dev.elistrr.optimizer.WinMouseState;
import dev.elistrr.optimizer.v1_8_9.BlockLight;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

@Mixin(targets = "ave", remap = false)
public abstract class MinecraftMixin {
    private static boolean optFieldsInit = false;
    private static boolean optConfigInit = false;
    private static boolean optPerspectiveWasDown = false;
    private static String optLastLazyMode = null;
    private static String optLastFpsMode = null;
    private static long optLastTickMs = 0L;
    private static long optLastSpikeLogMs = 0L;
    private static Field fWorld;
    private static Field fPlayer;
    private static Field fScreen;
    private static Field fGameDir;
    private static Field fGs;
    private static Field fShowDebug;
    private static Field fShowProfiler;
    private static Field fMaxFps;
    private static Field fRenderGlobal;
    private static Method mLoadRenderers;
    private static Method mMarkRange;
    private static Field fPerspectiveKey;
    private static Field fSneakKey;
    private static Field fThirdPerson;
    private static Field fEntityRenderer;
    private static Method mKeyCode;
    private static Method mIsPressed;
    private static Method mIsKeyDown;
    private static Method mGetRenderView;
    private static Method mGetPackRepo;
    private static Method mLoadEntityShader;
    private static Method mGetHeldItem;
    private static Method mGetItemName;
    private static Method mIsBurning;
    private static Field fEntX;
    private static Field fEntY;
    private static Field fEntZ;

    private static void ensureFields() throws Exception {
        if (optFieldsInit) {
            return;
        }
        Class<?> mcCls = Class.forName("ave");
        Class<?> gsCls = Class.forName("avh");
        Class<?> kbCls = Class.forName("avb");
        Class<?> erCls = Class.forName("bfk");
        Class<?> entCls = Class.forName("pk");
        fWorld = mcCls.getField("f");
        fPlayer = mcCls.getField("h");
        fScreen = mcCls.getField("m");
        fGameDir = mcCls.getField("v");
        fGs = mcCls.getField("t");
        fShowDebug = Class.forName("avh").getField("aC");
        fShowProfiler = Class.forName("avh").getField("aD");
        fMaxFps = gsCls.getField("g");
        fRenderGlobal = mcCls.getField("g");
        mLoadRenderers = Class.forName("bfr").getMethod("a");
        mMarkRange = Class.forName("bfr").getMethod("a", int.class, int.class, int.class, int.class, int.class, int.class);
        fPerspectiveKey = gsCls.getField("ao");
        fSneakKey = gsCls.getField("ad");
        fThirdPerson = gsCls.getField("aB");
        fEntityRenderer = mcCls.getField("o");
        mKeyCode = kbCls.getMethod("i");
        mIsPressed = kbCls.getMethod("f");
        mIsKeyDown = kbCls.getMethod("d");
        mGetRenderView = mcCls.getMethod("ac");
        mGetPackRepo = mcCls.getMethod("R");
        mLoadEntityShader = erCls.getMethod("a", entCls);
        Class<?> playerCls = Class.forName("wn");
        Class<?> stackCls = Class.forName("zx");
        mGetHeldItem = playerCls.getMethod("bA");
        mGetItemName = stackCls.getMethod("a");
        mIsBurning = entCls.getMethod("aJ");
        fEntX = entCls.getField("s");
        fEntY = entCls.getField("t");
        fEntZ = entCls.getField("u");
        optFieldsInit = true;
    }

    @Inject(
        method = "s()V",
        at = @At(value = "INVOKE", target = "Lavb;f()Z", ordinal = 0, shift = At.Shift.BEFORE),
        remap = false
    )
    private void optDrainVanillaPerspective(CallbackInfo ci) {
        try {
            ensureFields();
            Object gs = fGs.get(this);
            Object kb = fPerspectiveKey.get(gs);
            int code = ((Integer) mKeyCode.invoke(kb)).intValue();
            if (code >= -100 && code < 0) {
                while (((Boolean) mIsPressed.invoke(kb)).booleanValue()) {
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static void optSyncVanillaOptions(Object gs) {
        try {
            OptimizerConfig cfg = OptimizerConfig.get();
            Class<?> gsCls = gs.getClass();
            Field fClouds = gsCls.getField("h");
            Field fShadows = gsCls.getField("W");
            Field fAltBlocks = gsCls.getField("v");
            boolean changed = false;
            if (fClouds.getInt(gs) != cfg.cloudsMode) {
                fClouds.setInt(gs, cfg.cloudsMode);
                changed = true;
            }
            if (fShadows.getBoolean(gs) != cfg.entityShadows) {
                fShadows.setBoolean(gs, cfg.entityShadows);
                changed = true;
            }
            if (fAltBlocks.getBoolean(gs) != cfg.alternateBlocks) {
                fAltBlocks.setBoolean(gs, cfg.alternateBlocks);
                changed = true;
            }
            if (changed) {
                gsCls.getMethod("b").invoke(gs);
                OptimizerDebug.log("1.8.9 vanilla options synced");
            }
        } catch (Throwable ex) {
            OptimizerDebug.log("1.8.9 vanilla options sync error: " + ex);
        }
    }

    @Inject(method = "s()V", at = @At("HEAD"), remap = false)
    private void optInitTick(CallbackInfo ci) {
        try {
            ensureFields();
            if (!optConfigInit) {
                optConfigInit = true;
                File dir = (File) fGameDir.get(this);
                OptimizerConfig.get().init(dir);
                PackResourceReader.notifyReloadIfChanged(mGetPackRepo.invoke(this), "b");
                optSyncVanillaOptions(fGs.get(this));
                OptimizerDebug.log("1.8.9 OptimizerConfig initialized dir=" + dir);
            }
            if (OptimizerConfig.get().debugProfiler && fShowDebug.getBoolean(fGs.get(this))) {
                fShowProfiler.setBoolean(fGs.get(this), true);
            }
            long now = System.currentTimeMillis();
            if (optLastTickMs != 0L && fWorld.get(this) != null && fScreen.get(this) == null) {
                long gap = now - optLastTickMs;
                if (gap > 60L && now - optLastSpikeLogMs > 1000L) {
                    optLastSpikeLogMs = now;
                    OptimizerDebug.log("1.8.9 tickGap=" + gap + "ms");
                }
            }
            optLastTickMs = now;

            if (ChunkRegions.switchTo(ComModBridge.renderRegions())) {
                mLoadRenderers.invoke(fRenderGlobal.get(this));
            }
            if (fWorld.get(this) == null || fScreen.get(this) != null) {
                optPerspectiveWasDown = false;
                if (fWorld.get(this) != null) {
                    checkLazyChunkReload();
                }
                return;
            }
            checkLazyChunkReload();
            if (DynamicLights.shouldUpdate(OptimizerConfig.get().dynamicLights)) {
                Object player = fPlayer.get(this);
                if (player != null) {
                    int lvl = 0;
                    Object held = mGetHeldItem.invoke(player);
                    if (held != null) {
                        lvl = DynamicLights.itemLightLevel((String) mGetItemName.invoke(held));
                    }
                    if (((Boolean) mIsBurning.invoke(player)).booleanValue() && lvl < 15) {
                        lvl = 15;
                    }
                    DynamicLights.move(fEntX.getDouble(player), fEntY.getDouble(player) + 1.0, fEntZ.getDouble(player), lvl);
                }
            }
            optRebuildLit();
            Object gs = fGs.get(this);
            Object kb = fPerspectiveKey.get(gs);
            int code = ((Integer) mKeyCode.invoke(kb)).intValue();
            if (code >= -100 && code < 0) {
                while (((Boolean) mIsPressed.invoke(kb)).booleanValue()) {
                }
                int mouseBtn = code + 100;
                int btnCount = Mouse.getButtonCount();
                boolean lwjglDown = mouseBtn >= 0 && mouseBtn < btnCount && Mouse.isButtonDown(mouseBtn);
                boolean isXBtn = mouseBtn == 3 || mouseBtn == 4;
                boolean winAvail = isXBtn && WinMouseState.isAvailable();
                boolean winDown = winAvail && Display.isActive() && WinMouseState.isXButtonDown(mouseBtn);
                boolean down = winAvail ? winDown : lwjglDown;
                boolean sneak = ((Boolean) mIsKeyDown.invoke(fSneakKey.get(gs))).booleanValue();
                if (down && !optPerspectiveWasDown) {
                    int view = fThirdPerson.getInt(gs) + 1;
                    if (view > 2) {
                        view = 0;
                    }
                    fThirdPerson.setInt(gs, view);
                    Object er = fEntityRenderer.get(this);
                    if (view == 0) {
                        mLoadEntityShader.invoke(er, mGetRenderView.invoke(this));
                    } else if (view == 1) {
                        mLoadEntityShader.invoke(er, new Object[]{null});
                    }
                    OptimizerDebug.log("1.8.9 perspective toggled -> " + view + " sneak=" + sneak);
                }
                optPerspectiveWasDown = down;
            } else {
                optPerspectiveWasDown = false;
            }
        } catch (Throwable ex) {
            OptimizerDebug.log("1.8.9 tick error: " + ex);
        }
    }

    @Redirect(
        method = {"a(Lbdb;Ljava/lang/String;)V", "a(Ljava/lang/String;Ljava/lang/String;Ladp;)V"},
        at = @At(value = "INVOKE", target = "Ljava/lang/System;gc()V"),
        remap = false
    )
    private void optNoForcedCleanup() {
    }

    @Inject(method = "a(Lbdb;Ljava/lang/String;)V", at = @At("RETURN"), remap = false)
    private void optForgetOldWorld(CallbackInfo ci) {
        EntityCulling.forgetWorld();
        DynamicLights.forgetWorld();
        HudCacheState.invalidate();
    }

    private void optRebuildLit() throws Exception {
        int[] at = DynamicLights.nextChanged();
        if (at == null) {
            return;
        }
        Object rg = fRenderGlobal.get(this);
        BlockLight.marking = true;
        try {
            for (; at != null; at = DynamicLights.nextChanged()) {
                mMarkRange.invoke(rg, at[0], at[1], at[2], at[0], at[1], at[2]);
            }
        } finally {
            BlockLight.marking = false;
        }
    }

    private void checkLazyChunkReload() {
        try {
            String curLazy = ComModBridge.lazyChunkMode();
            if (optLastLazyMode == null) {
                optLastLazyMode = curLazy;
            } else if (!optLastLazyMode.equals(curLazy)) {
                optLastLazyMode = curLazy;
                Object rg = fRenderGlobal.get(this);
                if (rg != null) {
                    mLoadRenderers.invoke(rg);
                    OptimizerDebug.log("1.8.9 lazy chunk mode changed -> " + curLazy + " (reloaded chunks)");
                }
            }
        } catch (Throwable ignored) {
        }
    }

    @Inject(method = "j()I", at = @At("HEAD"), cancellable = true, remap = false)
    private void optLimitFps(CallbackInfoReturnable<Integer> cir) {
        try {
            ensureFields();
            if (!Display.isActive() && ComModBridge.limitUnfocusedFps()) {
                cir.setReturnValue(Integer.valueOf(ComModBridge.maxUnfocusedFps()));
                return;
            }
            if (fWorld.get(this) == null && fScreen.get(this) != null) {
                if (ComModBridge.limitMenuFps()) {
                    cir.setReturnValue(Integer.valueOf(ComModBridge.maxMenuFps()));
                } else {
                    cir.setReturnValue(Integer.valueOf(fMaxFps.getInt(fGs.get(this))));
                }
            }
        } catch (Throwable ignored) {
        }
    }

    @Inject(method = "b(Ljava/lang/String;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void optSuppressGlError(String message, CallbackInfo ci) {
        if (!OptimizerConfig.get().showGlErrors) {
            ci.cancel();
        }
    }

    @Inject(method = "e()V", at = @At("RETURN"), remap = false)
    private void optRefreshResources(CallbackInfo ci) {
        try {
            ensureFields();
            PackResourceReader.notifyReload(mGetPackRepo.invoke(this), "b");
        } catch (Throwable ex) {
            OptimizerDebug.log("1.8.9 pack reload error: " + ex);
        }
    }

    @Inject(method = "h()V", at = @At("HEAD"), remap = false)
    private void optSmoothFps(CallbackInfo ci) {
        try {
            ensureFields();
            String mode = "normal";
            if (!Display.isActive() && ComModBridge.limitUnfocusedFps()) {
                int target = ComModBridge.maxUnfocusedFps();
                mode = "unfocused:" + target;
                Display.sync(target);
            } else if (fWorld.get(this) == null && fScreen.get(this) != null && ComModBridge.limitMenuFps()) {
                int target = ComModBridge.maxMenuFps();
                mode = "menu:" + target;
                Display.sync(target);
            }
            if (!mode.equals(optLastFpsMode)) {
                optLastFpsMode = mode;
                OptimizerDebug.log("1.8.9 fpsLimit -> " + mode);
            }
            FrameStats.record("1.8.9", fWorld.get(this) != null && fScreen.get(this) == null && Display.isActive());
        } catch (Throwable ignored) {
        }
        Lagometer.recordFrame();
        FastRenderHelper.syncHints();
        if (OptimizerConfig.get().smoothFps) {
            GL11.glFlush();
        }
    }
}