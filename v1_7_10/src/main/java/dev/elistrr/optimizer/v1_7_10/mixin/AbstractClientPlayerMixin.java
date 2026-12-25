package dev.elistrr.optimizer.v1_7_10.mixin;

import dev.elistrr.optimizer.OptiFineCapeManager;
import dev.elistrr.optimizer.OptimizerConfig;
import dev.elistrr.optimizer.OptimizerDebug;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.awt.image.BufferedImage;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

@Mixin(targets = "blg", remap = false)
public abstract class AbstractClientPlayerMixin {
    private static boolean capeInit = false;
    private static Method mGetName;
    private static Method mMcInstance;
    private static Method mGetTexMgr;
    private static Method mRegDynTex;
    private static Constructor<?> cDynTex;

    private static void ensureCapeRefl() throws Exception {
        if (capeInit) {
            return;
        }
        Class<?> player = Class.forName("yz");
        Class<?> mc = Class.forName("bao");
        Class<?> dyn = Class.forName("bpq");
        mGetName = player.getMethod("b_");
        mMcInstance = mc.getMethod("B");
        mGetTexMgr = mc.getMethod("P");
        cDynTex = dyn.getConstructor(BufferedImage.class);
        mRegDynTex = Class.forName("bqf").getMethod("a", String.class, dyn);
        capeInit = true;
    }

    private Object resolveOptiFineCape() {
        try {
            ensureCapeRefl();
            String name = (String) mGetName.invoke(this);
            if (name == null || name.isEmpty()) {
                return null;
            }
            Object cached = OptiFineCapeManager.getCached(name);
            if (cached == OptiFineCapeManager.NO_CAPE) {
                return null;
            }
            if (cached != null) {
                return cached;
            }
            BufferedImage pending = OptiFineCapeManager.pollPending(name);
            if (pending != null) {
                Object mc = mMcInstance.invoke(null);
                Object tm = mGetTexMgr.invoke(mc);
                Object dyn = cDynTex.newInstance(pending);
                Object loc = mRegDynTex.invoke(tm, "ofcape_" + name, dyn);
                OptiFineCapeManager.putCached(name, loc);
                return loc;
            }
            OptiFineCapeManager.request(name);
        } catch (Throwable ex) {
            OptimizerDebug.log("1.7.10 OptiFine cape error: " + ex);
        }
        return null;
    }

    @Inject(method = "o()Z", at = @At("HEAD"), cancellable = true, remap = false)
    private void optHasCape(CallbackInfoReturnable<Boolean> cir) {
        if (!OptimizerConfig.get().showCapes) {
            cir.setReturnValue(Boolean.FALSE);
            return;
        }
        if (resolveOptiFineCape() != null) {
            cir.setReturnValue(Boolean.TRUE);
        }
    }

    @Inject(method = "s()Lbqx;", at = @At("HEAD"), cancellable = true, remap = false)
    private void optGetCape(CallbackInfoReturnable<Object> cir) {
        if (!OptimizerConfig.get().showCapes) {
            return;
        }
        Object loc = resolveOptiFineCape();
        if (loc != null) {
            cir.setReturnValue(loc);
        }
    }
}