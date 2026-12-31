package dev.elistrr.optimizer.v1_7_10.mixin;

import dev.elistrr.optimizer.CullHolder;
import dev.elistrr.optimizer.CullState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

@Mixin(targets = "sa", remap = false)
public abstract class EntityMixin implements CullHolder {
    private CullState optCull;

    private static boolean optInit = false;
    private static Field fWorld;
    private static Field fPosX;
    private static Field fPosY;
    private static Field fPosZ;
    private static Field fYOffset;
    private static Field fBox;
    private static Field fMinY;
    private static Field fMaxY;
    private static Method mChunkExists;
    private static Method mGetBlock;
    private static Method mIsOpaque;
    private static Method mGetLightInt;
    private static Method mGetLightFloat;

    @Override
    public CullState optCullState() {
        if (optCull == null) {
            optCull = new CullState();
        }
        return optCull;
    }

    private static void ensureInit() throws Exception {
        if (optInit) {
            return;
        }
        Class<?> ent = Class.forName("sa");
        Class<?> box = Class.forName("azt");
        Class<?> world = Class.forName("ahb");
        Class<?> block = Class.forName("aji");
        fWorld = ent.getField("o");
        fPosX = ent.getField("s");
        fPosY = ent.getField("t");
        fPosZ = ent.getField("u");
        fYOffset = ent.getField("L");
        fBox = ent.getField("C");
        fMinY = box.getField("b");
        fMaxY = box.getField("e");
        mChunkExists = world.getMethod("d", int.class, int.class, int.class);
        mGetBlock = world.getMethod("a", int.class, int.class, int.class);
        mIsOpaque = block.getMethod("c");
        mGetLightInt = world.getMethod("c", int.class, int.class, int.class, int.class);
        mGetLightFloat = world.getMethod("n", int.class, int.class, int.class);
        optInit = true;
    }

    private static int floor(double d) {
        int i = (int) d;
        return d < (double) i ? i - 1 : i;
    }

    private static int resolveSafeY(Object self, Object world, int bx, int bz) throws Exception {
        Object bb = fBox.get(self);
        double eye = (fMaxY.getDouble(bb) - fMinY.getDouble(bb)) * 0.66;
        int by = floor(fPosY.getDouble(self) - (double) fYOffset.getFloat(self) + eye);
        if (by >= 0 && by < 255) {
            Object blk = mGetBlock.invoke(world, Integer.valueOf(bx), Integer.valueOf(by), Integer.valueOf(bz));
            if (blk != null && ((Boolean) mIsOpaque.invoke(blk)).booleanValue()) {
                return by + 1;
            }
        }
        return -1;
    }

    @Inject(method = "c(F)I", at = @At("RETURN"), cancellable = true, remap = false)
    private void optFixBrightnessInt(float partialTicks, CallbackInfoReturnable<Integer> cir) {
        if (cir.getReturnValueI() != 0) {
            return;
        }
        try {
            ensureInit();
            Object world = fWorld.get(this);
            if (world == null) {
                return;
            }
            int bx = floor(fPosX.getDouble(this));
            int bz = floor(fPosZ.getDouble(this));
            if (!((Boolean) mChunkExists.invoke(world, Integer.valueOf(bx), Integer.valueOf(0), Integer.valueOf(bz))).booleanValue()) {
                return;
            }
            int safeY = resolveSafeY(this, world, bx, bz);
            if (safeY >= 0) {
                int fixed = ((Integer) mGetLightInt.invoke(world, Integer.valueOf(bx), Integer.valueOf(safeY), Integer.valueOf(bz), Integer.valueOf(0))).intValue();
                if (fixed > 0) {
                    cir.setReturnValue(Integer.valueOf(fixed));
                }
            }
        } catch (Throwable ignored) {
        }
    }

    @Inject(method = "d(F)F", at = @At("RETURN"), cancellable = true, remap = false)
    private void optFixBrightnessFloat(float partialTicks, CallbackInfoReturnable<Float> cir) {
        if (cir.getReturnValueF() > 0.0f) {
            return;
        }
        try {
            ensureInit();
            Object world = fWorld.get(this);
            if (world == null) {
                return;
            }
            int bx = floor(fPosX.getDouble(this));
            int bz = floor(fPosZ.getDouble(this));
            if (!((Boolean) mChunkExists.invoke(world, Integer.valueOf(bx), Integer.valueOf(0), Integer.valueOf(bz))).booleanValue()) {
                return;
            }
            int safeY = resolveSafeY(this, world, bx, bz);
            if (safeY >= 0) {
                float fixed = ((Float) mGetLightFloat.invoke(world, Integer.valueOf(bx), Integer.valueOf(safeY), Integer.valueOf(bz))).floatValue();
                if (fixed > 0.0f) {
                    cir.setReturnValue(Float.valueOf(fixed));
                }
            }
        } catch (Throwable ignored) {
        }
    }
}