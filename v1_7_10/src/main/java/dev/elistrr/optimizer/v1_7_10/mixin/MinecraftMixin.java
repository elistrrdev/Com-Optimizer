package dev.elistrr.optimizer.v1_7_10.mixin;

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
import dev.elistrr.optimizer.v1_7_10.FrameProfiler;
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

@Mixin(targets = "bao", remap = false)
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
    private static final int LIT_CHUNKS_PER_TICK = 2;
    private static Field fPerspectiveKey;
    private static Field fSneakKey;
    private static Field fThirdPerson;
    private static Method mKeyCode;
    private static Method mIsPressed;
    private static Method mIsKeyDown;
    private static Method mGetPackRepo;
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
        Class<?> mcCls = Class.forName("bao");
        Class<?> gsCls = Class.forName("bbj");
        Class<?> kbCls = Class.forName("bal");
        fWorld = mcCls.getField("f");
        fPlayer = mcCls.getField("h");
        fScreen = mcCls.getField("n");
        fGameDir = mcCls.getField("w");
        fGs = mcCls.getField("u");
        fShowDebug = Class.forName("bbj").getField("ax");
        fShowProfiler = Class.forName("bbj").getField("ay");
        fMaxFps = gsCls.getField("h");
        fRenderGlobal = mcCls.getField("g");
        mLoadRenderers = Class.forName("bma").getMethod("a");
        mMarkRange = Class.forName("bma").getMethod("a", int.class, int.class, int.class, int.class, int.class, int.class);
        fPerspectiveKey = gsCls.getField("ak");
        fSneakKey = gsCls.getField("Z");
        fThirdPerson = gsCls.getField("aw");
        mKeyCode = kbCls.getMethod("i");
        mIsPressed = kbCls.getMethod("f");
        mIsKeyDown = kbCls.getMethod("d");
        mGetPackRepo = mcCls.getMethod("R");
        Class<?> playerCls = Class.forName("yz");
        Class<?> stackCls = Class.forName("add");
        Class<?> entCls = Class.forName("sa");
        mGetHeldItem = playerCls.getMethod("bF");
        mGetItemName = stackCls.getMethod("a");
        mIsBurning = entCls.getMethod("aA");
        fEntX = entCls.getField("s");
        fEntY = entCls.getField("t");
        fEntZ = entCls.getField("u");
        optFieldsInit = true;
    }

    @Inject(
        method = "p()V",
        at = @At(value = "INVOKE", target = "Lbal;f()Z", ordinal = 0, shift = At.Shift.BEFORE),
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
            Field fClouds = gsCls.getField("k");
            Field fShowCape = gsCls.getField("x");
            Field fRenderDistance = gsCls.getField("c");
            Field fAniso = gsCls.getField("I");
            boolean changed = false;
            if (fClouds.getBoolean(gs) != (cfg.cloudsMode > 0)) {
                fClouds.setBoolean(gs, cfg.cloudsMode > 0);
                changed = true;
            }
            if (fShowCape.getBoolean(gs) != cfg.showCapes) {
                fShowCape.setBoolean(gs, cfg.showCapes);
                changed = true;
            }
            if (fRenderDistance.getInt(gs) > 16) {
                fRenderDistance.setInt(gs, 16);
                changed = true;
            }
            int aniso = Math.max(1, cfg.anisotropicFiltering);
            if (fAniso.getInt(gs) != aniso) {
                Class<?> optCls = Class.forName("bbm");
                gsCls.getMethod("a", optCls, float.class).invoke(gs, optCls.getField("G").get(null), Float.valueOf(aniso));
                changed = true;
            }
            if (changed) {
                gsCls.getMethod("b").invoke(gs);
                OptimizerDebug.log("1.7.10 vanilla options synced");
            }
        } catch (Throwable ex) {
            OptimizerDebug.log("1.7.10 vanilla options sync error: " + ex);
        }
    }

    @Inject(method = "p()V", at = @At("HEAD"), remap = false)
    private void optInitTick(CallbackInfo ci) {
        FrameProfiler.beginTick();
        try {
            ensureFields();
            if (!optConfigInit) {
                optConfigInit = true;
                File dir = (File) fGameDir.get(this);
                OptimizerConfig.get().init(dir);
                PackResourceReader.notifyReloadIfChanged(mGetPackRepo.invoke(this), "b");
                optSyncVanillaOptions(fGs.get(this));
                OptimizerDebug.log("1.7.10 OptimizerConfig initialized dir=" + dir);
            }
            if (OptimizerConfig.get().debugProfiler && fShowDebug.getBoolean(fGs.get(this))) {
                fShowProfiler.setBoolean(fGs.get(this), true);
            }
            long now = System.currentTimeMillis();
            if (optLastTickMs != 0L && fWorld.get(this) != null && fScreen.get(this) == null) {
                long gap = now - optLastTickMs;
                if (gap > 60L && now - optLastSpikeLogMs > 1000L) {
                    optLastSpikeLogMs = now;
                    OptimizerDebug.log("1.7.10 tickGap=" + gap + "ms");
                }
            }
            optLastTickMs = now;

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
                boolean sneak = ((Boolean) mIsKeyDown.invoke(fSneakKey.get(gs))).booleanValue();
                boolean down = winAvail ? winDown : lwjglDown;
                if (!winAvail && mouseBtn == 3 && !down && btnCount > 4 && Mouse.isButtonDown(4)) {
                    boolean modDown = sneak
                        || org.lwjgl.input.Keyboard.isKeyDown(org.lwjgl.input.Keyboard.KEY_LSHIFT)
                        || org.lwjgl.input.Keyboard.isKeyDown(org.lwjgl.input.Keyboard.KEY_RSHIFT)
                        || org.lwjgl.input.Keyboard.isKeyDown(org.lwjgl.input.Keyboard.KEY_LCONTROL)
                        || org.lwjgl.input.Keyboard.isKeyDown(org.lwjgl.input.Keyboard.KEY_RCONTROL)
                        || Mouse.isButtonDown(0) || Mouse.isButtonDown(1) || Mouse.isButtonDown(2);
                    if (modDown) {
                        down = true;
                    }
                }
                if (down && !optPerspectiveWasDown) {
                    int view = fThirdPerson.getInt(gs) + 1;
                    if (view > 2) {
                        view = 0;
                    }
                    fThirdPerson.setInt(gs, view);
                    OptimizerDebug.log("1.7.10 perspective toggled -> " + view + " sneak=" + sneak);
                }
                optPerspectiveWasDown = down;
            } else {
                optPerspectiveWasDown = false;
            }
        } catch (Throwable ex) {
            OptimizerDebug.log("1.7.10 tick error: " + ex);
        }
    }

    @Inject(method = "p()V", at = @At("RETURN"), remap = false)
    private void optEndTick(CallbackInfo ci) {
        FrameProfiler.endTick();
    }

    @Redirect(
        method = {"a(Lbjf;Ljava/lang/String;)V", "a(Ljava/lang/String;Ljava/lang/String;Lahj;)V"},
        at = @At(value = "INVOKE", target = "Ljava/lang/System;gc()V"),
        remap = false
    )
    private void optNoForcedCleanup() {
    }

    @Inject(method = "a(Lbjf;Ljava/lang/String;)V", at = @At("RETURN"), remap = false)
    private void optForgetOldWorld(CallbackInfo ci) {
        EntityCulling.forgetWorld();
        DynamicLights.forgetWorld();
        HudCacheState.invalidate();
    }

    private void optRebuildLit() throws Exception {
        for (int i = 0; i < LIT_CHUNKS_PER_TICK; i++) {
            int[] at = DynamicLights.nextChanged();
            if (at == null) {
                return;
            }
            mMarkRange.invoke(fRenderGlobal.get(this), at[0], at[1], at[2], at[0], at[1], at[2]);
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
                    OptimizerDebug.log("1.7.10 lazy chunk mode changed -> " + curLazy + " (reloaded chunks)");
                }
            }
        } catch (Throwable ignored) {
        }
    }

    @Inject(method = "h()I", at = @At("HEAD"), cancellable = true, remap = false)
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

    @Inject(method = "c()V", at = @At("RETURN"), remap = false)
    private void optRefreshResources(CallbackInfo ci) {
        try {
            ensureFields();
            PackResourceReader.notifyReload(mGetPackRepo.invoke(this), "b");
        } catch (Throwable ex) {
            OptimizerDebug.log("1.7.10 pack reload error: " + ex);
        }
    }

    @Inject(method = "g()V", at = @At("HEAD"), remap = false)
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
                OptimizerDebug.log("1.7.10 fpsLimit -> " + mode);
            }
            FrameStats.record("1.7.10", fWorld.get(this) != null && fScreen.get(this) == null && Display.isActive());
        } catch (Throwable ignored) {
        }
        Lagometer.recordFrame();
        FastRenderHelper.syncHints();
        if (OptimizerConfig.get().smoothFps) {
            GL11.glFlush();
        }
    }
}