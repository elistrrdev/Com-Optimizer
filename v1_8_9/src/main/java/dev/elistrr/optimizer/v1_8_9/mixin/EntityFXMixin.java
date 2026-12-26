package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.ComModBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;

@Mixin(targets = "beb", remap = false)
public abstract class EntityFXMixin {
    private static boolean optInit = false;
    private static Field fNoClip;

    private void ensureInit() throws Exception {
        if (optInit) {
            return;
        }
        Class<?> cls = this.getClass();
        while (cls != null && !"pk".equals(cls.getName())) {
            cls = cls.getSuperclass();
        }
        if (cls == null) {
            cls = Class.forName("pk");
        }
        fNoClip = cls.getField("T");
        optInit = true;
    }

    @Inject(method = "t_()V", at = @At("HEAD"), remap = false)
    private void optParticlePhysics(CallbackInfo ci) {
        if (ComModBridge.useParticlePhysics()) {
            return;
        }
        try {
            ensureInit();
            fNoClip.setBoolean(this, true);
        } catch (Throwable ignored) {
        }
    }
}