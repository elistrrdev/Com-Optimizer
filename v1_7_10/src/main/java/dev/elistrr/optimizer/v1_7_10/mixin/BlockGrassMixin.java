package dev.elistrr.optimizer.v1_7_10.mixin;

import dev.elistrr.optimizer.OptimizerConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Method;

@Mixin(targets = "alh", remap = false)
public abstract class BlockGrassMixin {
    private static boolean optInit = false;
    private static Method mGetBiome;
    private static Method mGrassColor;

    private static void ensureInit() throws Exception {
        if (optInit) {
            return;
        }
        Class<?> ahl = Class.forName("ahl");
        Class<?> ahu = Class.forName("ahu");
        mGetBiome = ahl.getMethod("a", int.class, int.class);
        mGrassColor = ahu.getMethod("b", int.class, int.class, int.class);
        optInit = true;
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
                cir.setReturnValue((Integer) mGrassColor.invoke(biome, Integer.valueOf(x), Integer.valueOf(y), Integer.valueOf(z)));
            }
        } catch (Throwable ignored) {
        }
    }
}