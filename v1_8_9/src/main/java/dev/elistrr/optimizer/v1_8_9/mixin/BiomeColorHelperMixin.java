package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.CustomColorsManager;
import dev.elistrr.optimizer.OptimizerConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

@Mixin(targets = "aea", remap = false)
public abstract class BiomeColorHelperMixin {
    private static boolean optInit = false;
    private static Method mGetBiome;
    private static Method mColorAt;
    private static Field fTemp;
    private static Field fRain;

    private static void ensureInit() throws Exception {
        if (optInit) {
            return;
        }
        Class<?> adq = Class.forName("adq");
        Class<?> cj = Class.forName("cj");
        Class<?> ady = Class.forName("ady");
        Class<?> res = Class.forName("aea$a");
        mGetBiome = adq.getMethod("b", cj);
        mColorAt = res.getMethod("a", ady, cj);
        mColorAt.setAccessible(true);
        fTemp = ady.getField("ap");
        fRain = ady.getField("aq");
        optInit = true;
    }

    @Inject(method = "a(Ladq;Lcj;Laea$a;)I", at = @At("HEAD"), cancellable = true, remap = false)
    private static void optFlatBiomeColor(@Coerce Object world, @Coerce Object pos, @Coerce Object resolver, CallbackInfoReturnable<Integer> cir) {
        if (OptimizerConfig.get().smoothBiomes) {
            return;
        }
        try {
            ensureInit();
            Object biome = mGetBiome.invoke(world, pos);
            if (biome != null) {
                cir.setReturnValue((Integer) mColorAt.invoke(resolver, biome, pos));
            }
        } catch (Throwable ignored) {
        }
    }

    @Inject(method = "a(Ladq;Lcj;)I", at = @At("RETURN"), cancellable = true, remap = false)
    private static void optCustomGrassColor(@Coerce Object world, @Coerce Object pos, CallbackInfoReturnable<Integer> cir) {
        if (!OptimizerConfig.get().customColors) {
            return;
        }
        try {
            ensureInit();
            Object biome = mGetBiome.invoke(world, pos);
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

    @Inject(method = "b(Ladq;Lcj;)I", at = @At("RETURN"), cancellable = true, remap = false)
    private static void optCustomFoliageColor(@Coerce Object world, @Coerce Object pos, CallbackInfoReturnable<Integer> cir) {
        if (!OptimizerConfig.get().customColors) {
            return;
        }
        try {
            ensureInit();
            Object biome = mGetBiome.invoke(world, pos);
            if (biome != null) {
                int prev = cir.getReturnValue().intValue();
                int next = CustomColorsManager.sampleFoliageColor(fTemp.getFloat(biome), fRain.getFloat(biome), prev);
                if (next != prev) {
                    cir.setReturnValue(Integer.valueOf(next));
                }
            }
        } catch (Throwable ignored) {
        }
    }

    @Inject(method = "c(Ladq;Lcj;)I", at = @At("RETURN"), cancellable = true, remap = false)
    private static void optCustomWaterColor(@Coerce Object world, @Coerce Object pos, CallbackInfoReturnable<Integer> cir) {
        if (!OptimizerConfig.get().customColors) {
            return;
        }
        try {
            ensureInit();
            Object biome = mGetBiome.invoke(world, pos);
            if (biome != null) {
                int prev = cir.getReturnValue().intValue();
                int next = CustomColorsManager.sampleWaterColor(fTemp.getFloat(biome), fRain.getFloat(biome), prev);
                if (next != prev) {
                    cir.setReturnValue(Integer.valueOf(next));
                }
            }
        } catch (Throwable ignored) {
        }
    }
}