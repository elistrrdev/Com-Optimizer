package dev.elistrr.optimizer.v1_7_10.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;

@Mixin(targets = "sv", remap = false)
public abstract class EntityLivingBaseMixin {
    private static boolean optInit = false;
    private static Field fPosX;
    private static Field fPosY;
    private static Field fPosZ;
    private static Field fNewX;
    private static Field fNewY;
    private static Field fNewZ;

    private void ensureInit() throws Exception {
        if (optInit) {
            return;
        }
        Class<?> sv = this.getClass();
        while (sv != null && !"sv".equals(sv.getName())) {
            sv = sv.getSuperclass();
        }
        Class<?> sa = sv != null ? sv.getSuperclass() : Class.forName("sa");
        if (sv == null) {
            sv = Class.forName("sv");
        }
        fPosX = sa.getField("s");
        fPosY = sa.getField("t");
        fPosZ = sa.getField("u");
        fNewX = sv.getDeclaredField("bh");
        fNewY = sv.getDeclaredField("bi");
        fNewZ = sv.getDeclaredField("bj");
        fNewX.setAccessible(true);
        fNewY.setAccessible(true);
        fNewZ.setAccessible(true);
        optInit = true;
    }

    @Inject(method = "a(DDDFFI)V", at = @At("RETURN"), remap = false)
    private void optDeadbandInterp(double x, double y, double z, float yaw, float pitch, int steps, CallbackInfo ci) {
        try {
            ensureInit();
            double px = fPosX.getDouble(this);
            double py = fPosY.getDouble(this);
            double pz = fPosZ.getDouble(this);
            if (Math.abs(px - x) < 0.03125D && Math.abs(py - y) < 0.03125D && Math.abs(pz - z) < 0.03125D) {
                fNewX.setDouble(this, px);
                fNewY.setDouble(this, py);
                fNewZ.setDouble(this, pz);
            }
        } catch (Throwable ignored) {
        }
    }
}