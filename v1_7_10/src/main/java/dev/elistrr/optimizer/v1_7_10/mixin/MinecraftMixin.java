package dev.elistrr.optimizer.v1_7_10.mixin;

import dev.elistrr.optimizer.ComModBridge;
import dev.elistrr.optimizer.OptimizerConfig;
import dev.elistrr.optimizer.OptimizerDebug;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.File;
import java.lang.reflect.Field;

@Mixin(targets = "bao", remap = false)
public abstract class MinecraftMixin {
    private static boolean optInitDone = false;
    private static Field fWorld;
    private static Field fScreen;
    private static Field fGameDir;

    private static void ensureFields() throws Exception {
        if (optInitDone) {
            return;
        }
        Class<?> mcCls = Class.forName("bao");
        fWorld = mcCls.getField("f");
        fScreen = mcCls.getField("n");
        fGameDir = mcCls.getField("w");
        optInitDone = true;
    }

    @Inject(method = "p()V", at = @At("HEAD"), remap = false)
    private void optInitTick(CallbackInfo ci) {
        if (!optInitDone) {
            try {
                ensureFields();
                File dir = (File) fGameDir.get(this);
                OptimizerConfig.get().init(dir);
                OptimizerDebug.log("1.7.10 OptimizerConfig initialized dir=" + dir);
            } catch (Throwable ex) {
                OptimizerDebug.log("1.7.10 init error: " + ex);
            }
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
            if (fWorld.get(this) == null && fScreen.get(this) != null && ComModBridge.limitMenuFps()) {
                cir.setReturnValue(Integer.valueOf(ComModBridge.maxMenuFps()));
            }
        } catch (Throwable ignored) {
        }
    }

    @Inject(method = "g()V", at = @At("HEAD"), remap = false)
    private void optSmoothFps(CallbackInfo ci) {
        if (OptimizerConfig.get().smoothFps) {
            GL11.glFinish();
        }
    }
}