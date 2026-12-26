package dev.elistrr.optimizer.v1_7_10.mixin;

import dev.elistrr.optimizer.AnimationFilter;
import dev.elistrr.optimizer.ComModBridge;
import dev.elistrr.optimizer.CustomSkyManager;
import dev.elistrr.optimizer.OptimizerConfig;
import dev.elistrr.optimizer.OptimizerDebug;
import dev.elistrr.optimizer.v1_7_10.FrameProfiler;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

@Mixin(targets = "bma", remap = false)
public abstract class RenderGlobalMixin {
    private static boolean optLeavesInit = false;
    private static Object optLeaves1;
    private static Object optLeaves2;
    private static Method mSetLeavesFancy;
    private static boolean optCloudInit = false;
    private static Field fMc;
    private static Field fWorld;
    private static Field fGs;
    private static Field fFancy;
    private static Method mWorldTime;
    private static Method mCelestial;
    private static Method mRainStrength;
    private static long optLastUpdateFrame = 0L;
    private boolean optCloudSaved = false;
    private boolean optCloudModified = false;
    private boolean optCloudShifted = false;

    private void ensureCloudRefl() throws Exception {
        if (optCloudInit) {
            return;
        }
        Class<?> bma = Class.forName("bma");
        Class<?> bao = Class.forName("bao");
        Class<?> bbj = Class.forName("bbj");
        Class<?> ahb = Class.forName("ahb");
        fMc = bma.getDeclaredField("A");
        fMc.setAccessible(true);
        fWorld = bma.getDeclaredField("r");
        fWorld.setAccessible(true);
        fGs = bao.getField("u");
        fFancy = bbj.getField("i");
        mWorldTime = ahb.getMethod("J");
        mCelestial = ahb.getMethod("c", float.class);
        mRainStrength = ahb.getMethod("j", float.class);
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
                Class<?> blocks = Class.forName("ajn");
                Class<?> leavesCls = Class.forName("alt");
                optLeaves1 = blocks.getField("t").get(null);
                optLeaves2 = blocks.getField("u").get(null);
                mSetLeavesFancy = leavesCls.getMethod("b", boolean.class);
            }
            boolean fancy = mode == 2;
            mSetLeavesFancy.invoke(optLeaves1, Boolean.valueOf(fancy));
            mSetLeavesFancy.invoke(optLeaves2, Boolean.valueOf(fancy));
            OptimizerDebug.log("1.7.10 trees applied mode=" + mode + " fancy=" + fancy);
        } catch (Throwable ex) {
            OptimizerDebug.log("1.7.10 trees error: " + ex);
        }
    }

    @Inject(method = "a()V", at = @At("RETURN"), remap = false)
    private void optLoadRenderersPost(CallbackInfo ci) {
        applyTreesMode();
    }

    @Inject(method = "a(F)V", at = @At("HEAD"), remap = false)
    private void optSkyHead(float partialTicks, CallbackInfo ci) {
        if (!OptimizerConfig.get().sky) {
            GL11.glColorMask(false, false, false, false);
        }
    }

    @Inject(
        method = "a(F)V",
        at = @At(value = "INVOKE", target = "Lbqf;a(Lbqx;)V", ordinal = 1, shift = At.Shift.BEFORE),
        remap = false
    )
    private void optSunPre(float partialTicks, CallbackInfo ci) {
        boolean show = OptimizerConfig.get().sunAndMoon;
        GL11.glColorMask(show, show, show, show);
    }

    @Inject(
        method = "a(F)V",
        at = @At(value = "INVOKE", target = "Lbmh;a()I", ordinal = 2, shift = At.Shift.AFTER),
        remap = false
    )
    private void optSunPost(float partialTicks, CallbackInfo ci) {
        GL11.glColorMask(true, true, true, true);
    }

    @Inject(
        method = "a(F)V",
        at = @At(value = "INVOKE", target = "Lbqf;a(Lbqx;)V", ordinal = 2, shift = At.Shift.BEFORE),
        remap = false
    )
    private void optMoonPre(float partialTicks, CallbackInfo ci) {
        boolean show = OptimizerConfig.get().sunAndMoon;
        GL11.glColorMask(show, show, show, show);
    }

    @Inject(
        method = "a(F)V",
        at = @At(value = "INVOKE", target = "Lbmh;a()I", ordinal = 3, shift = At.Shift.AFTER),
        remap = false
    )
    private void optMoonPost(float partialTicks, CallbackInfo ci) {
        GL11.glColorMask(true, true, true, true);
    }

    @Inject(
        method = "a(F)V",
        at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glCallList(I)V", ordinal = 1, shift = At.Shift.BEFORE),
        remap = false
    )
    private void optStarsPre(float partialTicks, CallbackInfo ci) {
        boolean show = OptimizerConfig.get().stars;
        GL11.glColorMask(show, show, show, show);
    }

    @Inject(
        method = "a(F)V",
        at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glCallList(I)V", ordinal = 1, shift = At.Shift.AFTER),
        remap = false
    )
    private void optStarsPost(float partialTicks, CallbackInfo ci) {
        boolean show = OptimizerConfig.get().sky;
        GL11.glColorMask(show, show, show, show);
    }

    @Inject(method = "a(F)V", at = @At("RETURN"), remap = false)
    private void optSkyReturn(float partialTicks, CallbackInfo ci) {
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

    @ModifyConstant(method = "a(Lsv;Z)Z", constant = @Constant(intValue = 2, ordinal = 0), remap = false)
    private int optChunkUpdatesBudget(int orig) {
        OptimizerConfig cfg = OptimizerConfig.get();
        int count = Math.max(1, Math.min(5, cfg.chunkUpdates));
        if (cfg.dynamicUpdates) {
            count = Math.min(8, count * 2);
        }
        String lazy = ComModBridge.lazyChunkMode();
        if (lazy != null && !lazy.startsWith("Off")) {
            long now = System.currentTimeMillis();
            long minGap = "Ultra".equalsIgnoreCase(lazy) ? 60L : ("High".equalsIgnoreCase(lazy) ? 40L : ("Medium".equalsIgnoreCase(lazy) ? 25L : 15L));
            if (now - optLastUpdateFrame < minGap) {
                return 1;
            }
            optLastUpdateFrame = now;
        }
        return count;
    }

    @Inject(method = "a(Lsv;Lbmv;F)V", at = @At("HEAD"), remap = false)
    private void optProfileEntitiesPre(@Coerce Object entity, @Coerce Object camera, float partialTicks, CallbackInfo ci) {
        FrameProfiler.beginEntities();
    }

    @Inject(method = "a(Lsv;Lbmv;F)V", at = @At("RETURN"), remap = false)
    private void optProfileEntitiesPost(@Coerce Object entity, @Coerce Object camera, float partialTicks, CallbackInfo ci) {
        FrameProfiler.endEntities();
    }

    @Inject(method = "b(Ljava/lang/String;DDDDDD)Lbkm;", at = @At("HEAD"), cancellable = true, remap = false)
    private void optFilterParticle(String name, double x, double y, double z, double mx, double my, double mz, CallbackInfoReturnable<Object> cir) {
        if (!AnimationFilter.shouldSpawnParticleName(name, OptimizerConfig.get())) {
            cir.setReturnValue(null);
        }
    }

    @Inject(method = "b(F)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void optRenderCloudsPre(float partialTicks, CallbackInfo ci) {
        OptimizerConfig cfg = OptimizerConfig.get();
        if (cfg.cloudsMode == 0) {
            ci.cancel();
            return;
        }
        try {
            ensureCloudRefl();
            Object mc = fMc.get(this);
            Object gs = fGs.get(mc);
            optCloudSaved = fFancy.getBoolean(gs);
            boolean target = cfg.cloudsMode == 2;
            if (optCloudSaved != target) {
                fFancy.setBoolean(gs, target);
                optCloudModified = true;
            }
        } catch (Throwable ignored) {
        }
        if (cfg.cloudHeight > 0.01f) {
            GL11.glPushMatrix();
            GL11.glTranslatef(0.0f, cfg.cloudHeight * 128.0f, 0.0f);
            optCloudShifted = true;
        }
    }

    @Inject(method = "b(F)V", at = @At("RETURN"), remap = false)
    private void optRenderCloudsPost(float partialTicks, CallbackInfo ci) {
        if (optCloudShifted) {
            optCloudShifted = false;
            GL11.glPopMatrix();
        }
        if (optCloudModified) {
            optCloudModified = false;
            try {
                Object mc = fMc.get(this);
                Object gs = fGs.get(mc);
                fFancy.setBoolean(gs, optCloudSaved);
            } catch (Throwable ignored) {
            }
        }
    }
}