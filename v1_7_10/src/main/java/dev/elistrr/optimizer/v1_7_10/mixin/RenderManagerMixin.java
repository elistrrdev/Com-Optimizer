package dev.elistrr.optimizer.v1_7_10.mixin;

import dev.elistrr.optimizer.ComModBridge;
import dev.elistrr.optimizer.v1_7_10.WorldCulling;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Field;

@Mixin(targets = "bnn", remap = false)
public abstract class RenderManagerMixin {
    private static boolean optInit = false;
    private static Field fCamX;
    private static Field fCamY;
    private static Field fCamZ;
    private static Field fEntX;
    private static Field fEntY;
    private static Field fEntZ;
    private static Field fTicks;
    private static Field fPlayer;
    private static long lastDistRefreshMs = 0L;
    private static double cachedMaxDistSq = 48.0 * 48.0;

    private static void ensureInit() throws Exception {
        if (optInit) {
            return;
        }
        Class<?> rm = Class.forName("bnn");
        Class<?> ent = Class.forName("sa");
        fCamX = rm.getField("m");
        fCamY = rm.getField("n");
        fCamZ = rm.getField("o");
        fPlayer = rm.getField("i");
        fEntX = ent.getField("s");
        fEntY = ent.getField("t");
        fEntZ = ent.getField("u");
        fTicks = ent.getField("aa");
        optInit = true;
    }

    @Inject(method = "a(Lsa;FZ)Z", at = @At("HEAD"), cancellable = true, remap = false)
    private void optCullEntity(@Coerce Object entity, float partialTicks, boolean hideDebug, CallbackInfoReturnable<Boolean> cir) {
        if (entity == null) {
            return;
        }
        try {
            ensureInit();
            if (entity == fPlayer.get(this) || fTicks.getInt(entity) <= 0) {
                return;
            }
            long now = System.currentTimeMillis();
            if (now - lastDistRefreshMs > 500L) {
                lastDistRefreshMs = now;
                double d = ComModBridge.entityDistance();
                cachedMaxDistSq = d * d;
            }
            double dx = fEntX.getDouble(entity) - fCamX.getDouble(this);
            double dy = fEntY.getDouble(entity) - fCamY.getDouble(this);
            double dz = fEntZ.getDouble(entity) - fCamZ.getDouble(this);
            if (dx * dx + dy * dy + dz * dz > cachedMaxDistSq) {
                cir.setReturnValue(Boolean.FALSE);
            } else if (WorldCulling.hideEntity(this, entity, partialTicks)) {
                cir.setReturnValue(Boolean.FALSE);
            }
        } catch (Throwable ignored) {
        }
    }
}