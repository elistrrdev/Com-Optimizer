package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.ComModBridge;
import dev.elistrr.optimizer.v1_8_9.WorldCulling;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Field;

@Mixin(targets = "biu", remap = false)
public abstract class RenderManagerMixin {
    private static boolean optInit = false;
    private static Field fCamX;
    private static Field fCamY;
    private static Field fCamZ;
    private static Field fEntX;
    private static Field fEntY;
    private static Field fEntZ;
    private static Field fPlayer;

    private static void ensureInit() throws Exception {
        if (optInit) {
            return;
        }
        Class<?> rm = Class.forName("biu");
        Class<?> ent = Class.forName("pk");
        fCamX = rm.getField("h");
        fCamY = rm.getField("i");
        fCamZ = rm.getField("j");
        fPlayer = rm.getField("c");
        fEntX = ent.getField("s");
        fEntY = ent.getField("t");
        fEntZ = ent.getField("u");
        optInit = true;
    }

    @Inject(method = "a(Lpk;Lbia;DDD)Z", at = @At("HEAD"), cancellable = true, remap = false)
    private void optCullEntity(@Coerce Object entity, @Coerce Object camera, double camX, double camY, double camZ, CallbackInfoReturnable<Boolean> cir) {
        if (entity == null) {
            return;
        }
        try {
            ensureInit();
            if (entity == fPlayer.get(this)) {
                return;
            }
            double dx = fEntX.getDouble(entity) - fCamX.getDouble(this);
            double dy = fEntY.getDouble(entity) - fCamY.getDouble(this);
            double dz = fEntZ.getDouble(entity) - fCamZ.getDouble(this);
            double maxDist = ComModBridge.entityDistance();
            if (dx * dx + dy * dy + dz * dz > maxDist * maxDist) {
                cir.setReturnValue(Boolean.FALSE);
            }
        } catch (Throwable ignored) {
        }
    }

    @Inject(method = "a(Lpk;FZ)Z", at = @At("HEAD"), cancellable = true, remap = false)
    private void optCullHiddenEntity(@Coerce Object entity, float partialTicks, boolean hideDebug, CallbackInfoReturnable<Boolean> cir) {
        if (entity != null && WorldCulling.hideEntity(this, entity, partialTicks)) {
            cir.setReturnValue(Boolean.FALSE);
        }
    }
}