package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.ComModBridge;
import dev.elistrr.optimizer.DynamicLights;
import dev.elistrr.optimizer.FastRenderHelper;
import dev.elistrr.optimizer.Lagometer;
import dev.elistrr.optimizer.MsaaDisplayHelper;
import dev.elistrr.optimizer.OptimizerConfig;
import dev.elistrr.optimizer.OptimizerDebug;
import dev.elistrr.optimizer.WinMouseState;
import org.lwjgl.LWJGLException;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.PixelFormat;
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
    private static long optLastTickMs = 0L;
    private static long optLastSpikeLogMs = 0L;
    private static Field fWorld;
    private static Field fPlayer;
    private static Field fScreen;
    private static Field fGameDir;
    private static Field fGs;
    private static Field fPerspectiveKey;
    private static Field fSneakKey;
    private static Field fThirdPerson;
    private static Field fEntityRenderer;
    private static Method mKeyCode;
    private static Method mIsPressed;
    private static Method mIsKeyDown;
    private static Method mGetRenderView;
    private static Method mLoadEntityShader;
    private static Method mGetHeldItem;
    private static Method mGetItemName;
    private static Method mIsBurning;
    private static Field fEntX;
    private static Field fEntY;
    private static Field fEntZ;
    private static final double[] dlX = new double[32];
    private static final double[] dlY = new double[32];
    private static final double[] dlZ = new double[32];
    private static final int[] dlLvl = new int[32];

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
        fPerspectiveKey = gsCls.getField("ao");
        fSneakKey = gsCls.getField("ad");
        fThirdPerson = gsCls.getField("aB");
        fEntityRenderer = mcCls.getField("o");
        mKeyCode = kbCls.getMethod("i");
        mIsPressed = kbCls.getMethod("f");
        mIsKeyDown = kbCls.getMethod("d");
        mGetRenderView = mcCls.getMethod("ac");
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
                int drained = 0;
                while (((Boolean) mIsPressed.invoke(kb)).booleanValue()) {
                    drained++;
                }
                if (drained > 0) {
                    boolean sneak = ((Boolean) mIsKeyDown.invoke(fSneakKey.get(gs))).booleanValue();
                    OptimizerDebug.log("1.8.9 perspective drained=" + drained + " code=" + code + " sneak=" + sneak);
                }
            }
        } catch (Throwable ignored) {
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
                OptimizerDebug.log("1.8.9 OptimizerConfig initialized dir=" + dir);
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

            if (fWorld.get(this) == null || fScreen.get(this) != null) {
                optPerspectiveWasDown = false;
                return;
            }
            if (DynamicLights.shouldUpdate(OptimizerConfig.get().dynamicLights)) {
                Object player = fPlayer.get(this);
                int count = 0;
                if (player != null) {
                    int lvl = 0;
                    Object held = mGetHeldItem.invoke(player);
                    if (held != null) {
                        lvl = DynamicLights.itemLightLevel((String) mGetItemName.invoke(held));
                    }
                    if (((Boolean) mIsBurning.invoke(player)).booleanValue() && lvl < 15) {
                        lvl = 15;
                    }
                    if (lvl > 0) {
                        dlX[count] = fEntX.getDouble(player);
                        dlY[count] = fEntY.getDouble(player) + 1.0;
                        dlZ[count] = fEntZ.getDouble(player);
                        dlLvl[count] = lvl;
                        count++;
                    }
                }
                DynamicLights.setSources(dlX, dlY, dlZ, dlLvl, count);
            }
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
                if (down != optPerspectiveWasDown) {
                    OptimizerDebug.log("1.8.9 perspective mouseBtn=" + mouseBtn + "/" + btnCount + " down=" + down + " lwjgl=" + lwjglDown + " win32=" + winDown + " winAvail=" + winAvail + " sneak=" + sneak);
                }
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

    @Inject(method = "j()I", at = @At("HEAD"), cancellable = true, remap = false)
    private void optLimitFps(CallbackInfoReturnable<Integer> cir) {
        try {
            ensureFields();
            if (!Display.isActive() && ComModBridge.limitUnfocusedFps()) {
                cir.setReturnValue(Integer.valueOf(ComModBridge.maxUnfocusedFps()));
                return;
            }
            if (fWorld.get(this) == null && fScreen.get(this) != null && ComModBridge.limitMenuFps()) {
                cir.setReturnValue(Integer.valueOf(ComModBridge.maxMenuFps()));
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

    @Redirect(
        method = "ap()V",
        at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/Display;create(Lorg/lwjgl/opengl/PixelFormat;)V"),
        remap = false
    )
    private void optCreateDisplayMsaa(PixelFormat fmt) throws LWJGLException {
        File dir = null;
        try {
            ensureFields();
            dir = (File) fGameDir.get(this);
        } catch (Throwable ignored) {
        }
        MsaaDisplayHelper.createDisplay(fmt, dir);
    }

    @Inject(method = "h()V", at = @At("HEAD"), remap = false)
    private void optSmoothFps(CallbackInfo ci) {
        Lagometer.recordFrame();
        FastRenderHelper.syncHints();
        if (OptimizerConfig.get().smoothFps) {
            GL11.glFlush();
        }
    }
}