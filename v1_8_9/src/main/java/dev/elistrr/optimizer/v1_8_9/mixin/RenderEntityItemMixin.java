package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.OptimizerConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;

@Mixin(targets = "bjf", remap = false)
public abstract class RenderEntityItemMixin {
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
        Class<?> biv = Class.forName("biv");
        Class<?> biu = Class.forName("biu");
        Class<?> avh = Class.forName("avh");
        fRm = biv.getDeclaredField("b");
        fRm.setAccessible(true);
        fGs = biu.getField("g");
        fFancy = avh.getField("i");
        optInit = true;
    }

    @Inject(method = "a(Luz;DDDFF)V", at = @At("HEAD"), remap = false)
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

    @Inject(method = "a(Luz;DDDFF)V", at = @At("RETURN"), remap = false)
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