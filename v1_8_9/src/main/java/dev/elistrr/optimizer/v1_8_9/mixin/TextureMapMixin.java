package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.AnimationFilter;
import dev.elistrr.optimizer.OptimizerConfig;
import dev.elistrr.optimizer.OptimizerDebug;
import dev.elistrr.optimizer.TextureQuality;
import dev.elistrr.optimizer.v1_8_9.AtlasHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

@Mixin(targets = "bmh", remap = false)
public abstract class TextureMapMixin {
    private static boolean optInit = false;
    private static boolean optErrorLogged = false;
    private static Field fAnimated;
    private static Field fMipmap;
    private static Method mGetTexId;
    private static Method mBindTex;
    private static Method mGetIconName;
    private static Method mUpdateSprite;

    private static void ensureInit() throws Exception {
        if (optInit) {
            return;
        }
        Class<?> bmh = Class.forName("bmh");
        Class<?> bml = Class.forName("bml");
        Class<?> bmi = Class.forName("bmi");
        fAnimated = bmh.getDeclaredField("i");
        fAnimated.setAccessible(true);
        fMipmap = bmh.getDeclaredField("n");
        fMipmap.setAccessible(true);
        mGetTexId = bmh.getMethod("b");
        mBindTex = bml.getDeclaredMethod("b", int.class);
        mBindTex.setAccessible(true);
        mGetIconName = bmi.getMethod("i");
        mUpdateSprite = bmi.getMethod("j");
        optInit = true;
    }

    @Inject(method = "d()V", at = @At("HEAD"), cancellable = true, remap = false)
    private void optUpdateAnimations(CallbackInfo ci) {
        OptimizerConfig cfg = OptimizerConfig.get();
        try {
            ensureInit();
            int texId = ((Integer) mGetTexId.invoke(this)).intValue();
            int mip = fMipmap.getInt(this);
            TextureQuality.applyAtlasFilters(texId, mip);

            if (!cfg.terrainAnimated && !cfg.texturesAnimated) {
                ci.cancel();
                return;
            }
            boolean needsFilter = !cfg.terrainAnimated || !cfg.texturesAnimated
                || !cfg.waterAnimated || !cfg.lavaAnimated || !cfg.fireAnimated
                || !cfg.portalAnimated || !cfg.redstoneAnimated || cfg.smartAnimations;
            if (!needsFilter) {
                return;
            }
            mBindTex.invoke(null, Integer.valueOf(texId));
            List<?> sprites = (List<?>) fAnimated.get(this);
            for (int i = 0; i < sprites.size(); i++) {
                Object sprite = sprites.get(i);
                String name = (String) mGetIconName.invoke(sprite);
                if (AnimationFilter.shouldAnimateSprite(name, cfg)) {
                    mUpdateSprite.invoke(sprite);
                }
            }
            ci.cancel();
        } catch (Throwable ex) {
            if (!optErrorLogged) {
                optErrorLogged = true;
                OptimizerDebug.log("1.8.9 TextureMapMixin error: " + ex);
            }
            if (!cfg.terrainAnimated && !cfg.texturesAnimated) {
                ci.cancel();
            }
        }
    }

    @Inject(method = "b(Lbni;)V", at = @At("HEAD"), remap = false)
    private void optRegisterExtraTiles(@Coerce Object manager, CallbackInfo ci) {
        AtlasHook.register(this);
    }

    @Inject(method = "b(Lbni;)V", at = @At("RETURN"), remap = false)
    private void optIndexTiles(@Coerce Object manager, CallbackInfo ci) {
        AtlasHook.loaded(this);
    }

    @Inject(method = "a(Ljy;I)Ljy;", at = @At("HEAD"), cancellable = true, remap = false)
    private void optExtraTileLocation(@Coerce Object location, int level, CallbackInfoReturnable<Object> cir) {
        try {
            Object extra = AtlasHook.extraLocation(location, level);
            if (extra != null) {
                cir.setReturnValue(extra);
            }
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }
}