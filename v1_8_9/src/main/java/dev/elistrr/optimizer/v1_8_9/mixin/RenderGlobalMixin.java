package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.ComModBridge;
import dev.elistrr.optimizer.CustomSkyManager;
import dev.elistrr.optimizer.OptimizerConfig;
import dev.elistrr.optimizer.OptimizerDebug;
import dev.elistrr.optimizer.v1_8_9.LitChunk;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

@Mixin(targets = "bfr", remap = false)
public abstract class RenderGlobalMixin {
    private static boolean optLeavesInit = false;
    private static Object optLeaves1;
    private static Object optLeaves2;
    private static Method mSetLeavesFancy;
    private static boolean optCloudInit = false;
    private static Field fMc;
    private static Field fWorld;
    private static Field fGs;
    private static Field fClouds;
    private static Method mWorldTime;
    private static Method mCelestial;
    private static Method mRainStrength;
    private int optSavedClouds = -1;
    private boolean optCloudShifted = false;

    private void ensureCloudRefl() throws Exception {
        if (optCloudInit) {
            return;
        }
        Class<?> bfr = Class.forName("bfr");
        Class<?> ave = Class.forName("ave");
        Class<?> avh = Class.forName("avh");
        Class<?> adm = Class.forName("adm");
        fMc = bfr.getDeclaredField("h");
        fMc.setAccessible(true);
        fWorld = bfr.getDeclaredField("k");
        fWorld.setAccessible(true);
        fGs = ave.getField("t");
        fClouds = avh.getField("h");
        mWorldTime = adm.getMethod("L");
        mCelestial = adm.getMethod("c", float.class);
        mRainStrength = adm.getMethod("j", float.class);
        optCloudInit = true;
    }

    private static void applyTreesMode() {
        int mode = OptimizerConfig.get().treesMode;
        if (mode == 0) {
            return;
        }
        try {
            if (!optLeavesInit) {
                optLeavesInit = true;
                Class<?> blocks = Class.forName("afi");
                Class<?> leavesCls = Class.forName("ahs");
                optLeaves1 = blocks.getField("t").get(null);
                optLeaves2 = blocks.getField("u").get(null);
                mSetLeavesFancy = leavesCls.getMethod("b", boolean.class);
            }
            boolean fancy = mode == 2;
            mSetLeavesFancy.invoke(optLeaves1, Boolean.valueOf(fancy));
            mSetLeavesFancy.invoke(optLeaves2, Boolean.valueOf(fancy));
            OptimizerDebug.log("1.8.9 trees applied mode=" + mode + " fancy=" + fancy);
        } catch (Throwable ex) {
            OptimizerDebug.log("1.8.9 trees error: " + ex);
        }
    }

    @Inject(method = "a()V", at = @At("RETURN"), remap = false)
    private void optLoadRenderersPost(CallbackInfo ci) {
        applyTreesMode();
    }

    @Inject(method = "a(FI)V", at = @At("HEAD"), remap = false)
    private void optSkyHead(float partialTicks, int pass, CallbackInfo ci) {
        if (!OptimizerConfig.get().sky) {
            GL11.glColorMask(false, false, false, false);
        }
    }

    @Inject(
        method = "a(FI)V",
        at = @At(value = "INVOKE", target = "Lbmj;a(Ljy;)V", ordinal = 0, shift = At.Shift.BEFORE),
        remap = false
    )
    private void optSunPre(float partialTicks, int pass, CallbackInfo ci) {
        boolean show = OptimizerConfig.get().sunAndMoon;
        GL11.glColorMask(show, show, show, show);
    }

    @Inject(
        method = "a(FI)V",
        at = @At(value = "INVOKE", target = "Lbfx;b()V", ordinal = 1, shift = At.Shift.AFTER),
        remap = false
    )
    private void optSunPost(float partialTicks, int pass, CallbackInfo ci) {
        GL11.glColorMask(true, true, true, true);
    }

    @Inject(
        method = "a(FI)V",
        at = @At(value = "INVOKE", target = "Lbmj;a(Ljy;)V", ordinal = 1, shift = At.Shift.BEFORE),
        remap = false
    )
    private void optMoonPre(float partialTicks, int pass, CallbackInfo ci) {
        boolean show = OptimizerConfig.get().sunAndMoon;
        GL11.glColorMask(show, show, show, show);
    }

    @Inject(
        method = "a(FI)V",
        at = @At(value = "INVOKE", target = "Lbfx;b()V", ordinal = 2, shift = At.Shift.AFTER),
        remap = false
    )
    private void optMoonPost(float partialTicks, int pass, CallbackInfo ci) {
        GL11.glColorMask(true, true, true, true);
    }

    @Inject(
        method = "a(FI)V",
        at = @At(value = "INVOKE", target = "Lbfl;c(FFFF)V", ordinal = 1, shift = At.Shift.BEFORE),
        remap = false
    )
    private void optStarsPre(float partialTicks, int pass, CallbackInfo ci) {
        boolean show = OptimizerConfig.get().stars;
        GL11.glColorMask(show, show, show, show);
    }

    @Inject(
        method = "a(FI)V",
        at = @At(value = "INVOKE", target = "Lbfl;c(FFFF)V", ordinal = 2, shift = At.Shift.AFTER),
        remap = false
    )
    private void optStarsPost(float partialTicks, int pass, CallbackInfo ci) {
        boolean show = OptimizerConfig.get().sky;
        GL11.glColorMask(show, show, show, show);
    }

    @Inject(method = "a(FI)V", at = @At("RETURN"), remap = false)
    private void optSkyReturn(float partialTicks, int pass, CallbackInfo ci) {
        GL11.glColorMask(true, true, true, true);
        if (CustomSkyManager.hasLayers() && OptimizerConfig.get().sky) {
            try {
                ensureCloudRefl();
                Object world = fWorld.get(this);
                if (world != null) {
                    long wt = ((Long) mWorldTime.invoke(world)).longValue();
                    float ca = ((Float) mCelestial.invoke(world, Float.valueOf(partialTicks))).floatValue();
                    float rs = ((Float) mRainStrength.invoke(world, Float.valueOf(partialTicks))).floatValue();
                    CustomSkyManager.renderSky(wt, ca, rs);
                }
            } catch (Throwable ignored) {
            }
        }
    }

    @Inject(method = "b(FI)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void optRenderCloudsPre(float partialTicks, int pass, CallbackInfo ci) {
        OptimizerConfig cfg = OptimizerConfig.get();
        if (cfg.cloudsMode == 0) {
            ci.cancel();
            return;
        }
        try {
            ensureCloudRefl();
            Object mc = fMc.get(this);
            Object gs = fGs.get(mc);
            optSavedClouds = fClouds.getInt(gs);
            fClouds.setInt(gs, cfg.cloudsMode == 2 ? 2 : 1);
        } catch (Throwable ignored) {
            optSavedClouds = -1;
        }
        if (cfg.cloudHeight > 0.01f) {
            GL11.glPushMatrix();
            GL11.glTranslatef(0.0f, cfg.cloudHeight * 128.0f, 0.0f);
            optCloudShifted = true;
        }
    }

    @Inject(method = "b(FI)V", at = @At("RETURN"), remap = false)
    private void optRenderCloudsPost(float partialTicks, int pass, CallbackInfo ci) {
        if (optCloudShifted) {
            optCloudShifted = false;
            GL11.glPopMatrix();
        }
        if (optSavedClouds >= 0) {
            try {
                Object mc = fMc.get(this);
                Object gs = fGs.get(mc);
                fClouds.setInt(gs, optSavedClouds);
            } catch (Throwable ignored) {
            }
            optSavedClouds = -1;
        }
    }

    @ModifyConstant(method = "a(Ladf;DILpk;)I", constant = @Constant(doubleValue = 1.0), remap = false)
    private double optSkipTranslucentSort(double orig) {
        if (OptimizerConfig.get().translucentBlocks == 1) {
            return Double.MAX_VALUE;
        }
        return orig;
    }

    @Inject(method = "a(Lcj;Lbht;)Z", at = @At("HEAD"), cancellable = true, remap = false)
    private void optLightInBackground(@Coerce Object pos, @Coerce Object chunk, CallbackInfoReturnable<Boolean> cir) {
        if (((LitChunk) chunk).optOnlyLight()) {
            cir.setReturnValue(Boolean.FALSE);
        }
    }

    @ModifyVariable(method = "a(J)V", at = @At("HEAD"), argsOnly = true, remap = false)
    private long optChunkBudget(long finishTimeNano) {
        OptimizerConfig cfg = OptimizerConfig.get();
        String lazy = ComModBridge.lazyChunkMode();
        long now = System.nanoTime();
        long budget = finishTimeNano - now;
        if (budget <= 0L) {
            return finishTimeNano;
        }
        long scale = 1L;
        if (lazy != null && !lazy.startsWith("Off")) {
            if ("Ultra".equalsIgnoreCase(lazy)) {
                scale = 6L;
            } else if ("High".equalsIgnoreCase(lazy)) {
                scale = 4L;
            } else if ("Medium".equalsIgnoreCase(lazy)) {
                scale = 3L;
            } else {
                scale = 2L;
            }
        }
        long capped = budget / scale;
        long updatesLimit = Math.max(1L, cfg.chunkUpdates) * 2000000L;
        if (!cfg.dynamicUpdates && capped > updatesLimit) {
            capped = updatesLimit;
        }
        return now + Math.max(250000L, capped);
    }
}