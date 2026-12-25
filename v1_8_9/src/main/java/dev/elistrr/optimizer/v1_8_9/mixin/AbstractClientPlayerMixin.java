package dev.elistrr.optimizer.v1_8_9.mixin;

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

@Mixin(targets = "bet", remap = false)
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
        Class<?> player = Class.forName("wn");
        Class<?> mc = Class.forName("ave");
        Class<?> dyn = Class.forName("blz");
        mGetName = player.getMethod("e_");
        mMcInstance = mc.getMethod("A");
        mGetTexMgr = mc.getMethod("P");
        cDynTex = dyn.getConstructor(BufferedImage.class);
        mRegDynTex = Class.forName("bmj").getMethod("a", String.class, dyn);
        capeInit = true;
    }

    @Inject(method = "o()F", at = @At("HEAD"), cancellable = true, remap = false)
    private void optDynamicFov(CallbackInfoReturnable<Float> cir) {
        if (!OptimizerConfig.get().dynamicFov) {
            cir.setReturnValue(Float.valueOf(1.0f));
        }
    }

    @Inject(method = "k()Ljy;", at = @At("HEAD"), cancellable = true, remap = false)
    private void optOptiFineCape(CallbackInfoReturnable<Object> cir) {
        if (!OptimizerConfig.get().showCapes) {
            return;
        }
        try {
            ensureCapeRefl();
            String name = (String) mGetName.invoke(this);
            if (name == null || name.isEmpty()) {
                return;
            }
            Object cached = OptiFineCapeManager.getCached(name);
            if (cached == OptiFineCapeManager.NO_CAPE) {
                return;
            }
            if (cached != null) {
                cir.setReturnValue(cached);
                return;
            }
            BufferedImage pending = OptiFineCapeManager.pollPending(name);
            if (pending != null) {
                Object mc = mMcInstance.invoke(null);
                Object tm = mGetTexMgr.invoke(mc);
                Object dyn = cDynTex.newInstance(pending);
                Object loc = mRegDynTex.invoke(tm, "ofcape_" + name, dyn);
                OptiFineCapeManager.putCached(name, loc);
                cir.setReturnValue(loc);
                return;
            }
            OptiFineCapeManager.request(name);
        } catch (Throwable ex) {
            OptimizerDebug.log("1.8.9 OptiFine cape error: " + ex);
        }
    }
}