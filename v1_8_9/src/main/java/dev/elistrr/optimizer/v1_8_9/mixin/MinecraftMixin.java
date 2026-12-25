package dev.elistrr.optimizer.v1_8_9.mixin;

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

@Mixin(targets = "ave", remap = false)
public abstract class MinecraftMixin {
    private static boolean optInitDone = false;
    private static Field fWorld;
    private static Field fScreen;
    private static Field fGameDir;

    private static void ensureFields() throws Exception {
        if (optInitDone) {
            return;
        }
        Class<?> mcCls = Class.forName("ave");
        fWorld = mcCls.getField("f");
        fScreen = mcCls.getField("m");
        fGameDir = mcCls.getField("v");
        optInitDone = true;
    }

    @Inject(method = "s()V", at = @At("HEAD"), remap = false)
    private void optInitTick(CallbackInfo ci) {
        if (!optInitDone) {
            try {
                ensureFields();
                File dir = (File) fGameDir.get(this);
                OptimizerConfig.get().init(dir);
                OptimizerDebug.log("1.8.9 OptimizerConfig initialized dir=" + dir);
            } catch (Throwable ex) {
                OptimizerDebug.log("1.8.9 init error: " + ex);
            }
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

    @Inject(method = "h()V", at = @At("HEAD"), remap = false)
    private void optSmoothFps(CallbackInfo ci) {
        if (OptimizerConfig.get().smoothFps) {
            GL11.glFinish();
        }
    }
}