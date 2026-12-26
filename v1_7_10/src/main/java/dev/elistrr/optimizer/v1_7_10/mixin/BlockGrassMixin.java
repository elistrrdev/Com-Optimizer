package dev.elistrr.optimizer.v1_7_10.mixin;

import dev.elistrr.optimizer.CustomColorsManager;
import dev.elistrr.optimizer.OptimizerConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

@Mixin(targets = "alh", remap = false)
public abstract class BlockGrassMixin {
    private static boolean optInit = false;
    private static Method mGetBiome;
    private static Method mGrassColor;
    private static Method mGetBlock;
    private static Field fTopIcon;
    private static Field fTemp;
    private static Field fRain;

    private static void ensureInit() throws Exception {
        if (optInit) {
            return;
        }
        Class<?> ahl = Class.forName("ahl");
        Class<?> ahu = Class.forName("ahu");
        Class<?> alh = Class.forName("alh");
        mGetBiome = ahl.getMethod("a", int.class, int.class);
        mGrassColor = ahu.getMethod("b", int.class, int.class, int.class);
        mGetBlock = ahl.getMethod("a", int.class, int.class, int.class);
        fTopIcon = alh.getDeclaredField("b");
        fTopIcon.setAccessible(true);
        fTemp = ahu.getField("ao");
        fRain = ahu.getField("ap");
        optInit = true;
    }

    @Inject(method = "e(Lahl;IIII)Lrf;", at = @At("HEAD"), cancellable = true, remap = false)
    private void optBetterGrass(@Coerce Object world, int x, int y, int z, int side, CallbackInfoReturnable<Object> cir) {
        int mode = OptimizerConfig.get().betterGrass;
        if (mode == 0 || side < 2) {
            return;
        }
        try {
            ensureInit();
            if (mode == 2) {
                int dx = side == 4 ? -1 : (side == 5 ? 1 : 0);
                int dz = side == 2 ? -1 : (side == 3 ? 1 : 0);
                Object below = mGetBlock.invoke(world, Integer.valueOf(x + dx), Integer.valueOf(y - 1), Integer.valueOf(z + dz));
                if (below != this) {
                    return;
                }
            }
            Object top = fTopIcon.get(this);
            if (top != null) {
                cir.setReturnValue(top);
            }
        } catch (Throwable ignored) {
        }
    }

    @Inject(method = "d(Lahl;III)I", at = @At("HEAD"), cancellable = true, remap = false)
    private void optFlatGrassColor(@Coerce Object world, int x, int y, int z, CallbackInfoReturnable<Integer> cir) {
        if (OptimizerConfig.get().smoothBiomes) {
            return;
        }
        try {
            ensureInit();
            Object biome = mGetBiome.invoke(world, Integer.valueOf(x), Integer.valueOf(z));
            if (biome != null) {
                int col = ((Integer) mGrassColor.invoke(biome, Integer.valueOf(x), Integer.valueOf(y), Integer.valueOf(z))).intValue();
                col = CustomColorsManager.sampleGrassColor(fTemp.getFloat(biome), fRain.getFloat(biome), col);
                cir.setReturnValue(Integer.valueOf(col));
            }
        } catch (Throwable ignored) {
        }
    }

    @Inject(method = "d(Lahl;III)I", at = @At("RETURN"), cancellable = true, remap = false)
    private void optCustomGrassColor(@Coerce Object world, int x, int y, int z, CallbackInfoReturnable<Integer> cir) {
        if (!OptimizerConfig.get().customColors || !OptimizerConfig.get().smoothBiomes) {
            return;
        }
        try {
            ensureInit();
            Object biome = mGetBiome.invoke(world, Integer.valueOf(x), Integer.valueOf(z));
            if (biome != null) {
                int prev = cir.getReturnValue().intValue();
                int next = CustomColorsManager.sampleGrassColor(fTemp.getFloat(biome), fRain.getFloat(biome), prev);
                if (next != prev) {
                    cir.setReturnValue(Integer.valueOf(next));
                }
            }
        } catch (Throwable ignored) {
        }
    }
}