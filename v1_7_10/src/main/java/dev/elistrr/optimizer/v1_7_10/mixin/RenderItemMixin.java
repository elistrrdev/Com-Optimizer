package dev.elistrr.optimizer.v1_7_10.mixin;

import dev.elistrr.optimizer.OptimizerConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;

@Mixin(targets = "bny", remap = false)
public abstract class RenderItemMixin {
    private static boolean optInit = false;
    private static Field fRm;
    private static Field fGs;
    private static Field fFancy;
    private boolean optModified = false;
    private boolean optSaved = false;

    private void ensureInit() throws Exception {
        if (optInit) {
            return;
        }
        Class<?> bno = Class.forName("bno");
        Class<?> bnn = Class.forName("bnn");
        Class<?> bbj = Class.forName("bbj");
        fRm = bno.getDeclaredField("b");
        fRm.setAccessible(true);
        fGs = bnn.getField("l");
        fFancy = bbj.getField("i");
        optInit = true;
    }

    @Inject(method = "a(Lxk;DDDFF)V", at = @At("HEAD"), remap = false)
    private void optDroppedItemsPre(@Coerce Object item, double x, double y, double z, float yaw, float partialTicks, CallbackInfo ci) {
        int mode = OptimizerConfig.get().droppedItems;
        if (mode == 0) {
            return;
        }
        try {
            ensureInit();
            Object rm = fRm.get(this);
            Object gs = fGs.get(rm);
            if (gs != null) {
                optSaved = fFancy.getBoolean(gs);
                boolean target = mode == 2;
                if (optSaved != target) {
                    fFancy.setBoolean(gs, target);
                    optModified = true;
                }
            }
        } catch (Throwable ignored) {
        }
    }

    @Inject(method = "a(Lxk;DDDFF)V", at = @At("RETURN"), remap = false)
    private void optDroppedItemsPost(@Coerce Object item, double x, double y, double z, float yaw, float partialTicks, CallbackInfo ci) {
        if (!optModified) {
            return;
        }
        optModified = false;
        try {
            Object rm = fRm.get(this);
            Object gs = fGs.get(rm);
            if (gs != null) {
                fFancy.setBoolean(gs, optSaved);
            }
        } catch (Throwable ignored) {
        }
    }
}