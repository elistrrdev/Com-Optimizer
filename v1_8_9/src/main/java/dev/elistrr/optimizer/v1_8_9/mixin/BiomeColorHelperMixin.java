package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.OptimizerConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Method;

@Mixin(targets = "aea", remap = false)
public abstract class BiomeColorHelperMixin {
    private static boolean optInit = false;
    private static Method mGetBiome;
    private static Method mColorAt;

    private static void ensureInit(Object world, Object pos, Object resolver) throws Exception {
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
        optInit = true;
    }

    @Inject(method = "a(Ladq;Lcj;Laea$a;)I", at = @At("HEAD"), cancellable = true, remap = false)
    private static void optFlatBiomeColor(@Coerce Object world, @Coerce Object pos, @Coerce Object resolver, CallbackInfoReturnable<Integer> cir) {
        if (OptimizerConfig.get().smoothBiomes) {
            return;
        }
        try {
            ensureInit(world, pos, resolver);
            Object biome = mGetBiome.invoke(world, pos);
            if (biome != null) {
                cir.setReturnValue((Integer) mColorAt.invoke(resolver, biome, pos));
            }
        } catch (Throwable ignored) {
        }
    }
}