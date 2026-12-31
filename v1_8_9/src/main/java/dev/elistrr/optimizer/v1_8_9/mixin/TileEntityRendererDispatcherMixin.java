package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.ComModBridge;
import dev.elistrr.optimizer.v1_8_9.WorldCulling;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

@Mixin(targets = "bhc", remap = false)
public abstract class TileEntityRendererDispatcherMixin {
    private static boolean optInit = false;
    private static Field fX;
    private static Field fY;
    private static Field fZ;
    private static Method mDistSq;

    private static void ensureInit() throws Exception {
        if (optInit) {
            return;
        }
        Class<?> disp = Class.forName("bhc");
        Class<?> te = Class.forName("akw");
        fX = disp.getField("j");
        fY = disp.getField("k");
        fZ = disp.getField("l");
        mDistSq = te.getMethod("a", double.class, double.class, double.class);
        optInit = true;
    }

    @Inject(method = "a(Lakw;FI)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void optCullTileEntity(@Coerce Object te, float partialTicks, int destroyStage, CallbackInfo ci) {
        if (te == null) {
            return;
        }
        try {
            ensureInit();
            double x = fX.getDouble(this);
            double y = fY.getDouble(this);
            double z = fZ.getDouble(this);
            double maxDist = ComModBridge.tileEntityDistance();
            double distSq = ((Double) mDistSq.invoke(te, Double.valueOf(x), Double.valueOf(y), Double.valueOf(z))).doubleValue();
            if (distSq > maxDist * maxDist || destroyStage < 0 && WorldCulling.hideTile(this, te)) {
                ci.cancel();
            }
        } catch (Throwable ignored) {
        }
    }
}