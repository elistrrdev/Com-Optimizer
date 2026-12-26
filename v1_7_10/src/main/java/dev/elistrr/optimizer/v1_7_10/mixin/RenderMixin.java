package dev.elistrr.optimizer.v1_7_10.mixin;

import dev.elistrr.optimizer.OptimizerConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;

@Mixin(targets = "bno", remap = false)
public abstract class RenderMixin {
    private static boolean optInit = false;
    private static Field fRenderMgr;
    private static Field fGs;
    private static Field fFancy;
    private static boolean optSavedFancy = false;
    private static boolean optModifiedFancy = false;

    private static void ensureInit() throws Exception {
        if (optInit) {
            return;
        }
        fRenderMgr = Class.forName("bno").getDeclaredField("b");
        fRenderMgr.setAccessible(true);
        fGs = Class.forName("bnn").getField("l");
        fFancy = Class.forName("bbj").getField("i");
        optInit = true;
    }

    @Inject(method = "b(Lsa;DDDFF)V", at = @At("HEAD"), remap = false)
    private void optRenderShadowPre(@Coerce Object entity, double x, double y, double z, float shadowAlpha, float partialTicks, CallbackInfo ci) {
        if (!OptimizerConfig.get().entityShadows) {
            return;
        }
        try {
            ensureInit();
            Object rm = fRenderMgr.get(this);
            Object gs = fGs.get(rm);
            boolean cur = fFancy.getBoolean(gs);
            if (!cur) {
                optSavedFancy = false;
                optModifiedFancy = true;
                fFancy.setBoolean(gs, true);
            }
        } catch (Throwable ignored) {
        }
    }

    @Inject(method = "b(Lsa;DDDFF)V", at = @At("RETURN"), remap = false)
    private void optRenderShadowPost(@Coerce Object entity, double x, double y, double z, float shadowAlpha, float partialTicks, CallbackInfo ci) {
        if (!optModifiedFancy) {
            return;
        }
        optModifiedFancy = false;
        try {
            Object rm = fRenderMgr.get(this);
            Object gs = fGs.get(rm);
            fFancy.setBoolean(gs, optSavedFancy);
        } catch (Throwable ignored) {
        }
    }

    @Inject(method = "c(Lsa;DDDFF)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void optCancelShadowOnly(@Coerce Object entity, double x, double y, double z, float shadowAlpha, float partialTicks, CallbackInfo ci) {
        if (!OptimizerConfig.get().entityShadows) {
            ci.cancel();
        }
    }
}