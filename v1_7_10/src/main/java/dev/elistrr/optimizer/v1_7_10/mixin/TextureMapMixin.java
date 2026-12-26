package dev.elistrr.optimizer.v1_7_10.mixin;

import dev.elistrr.optimizer.AnimationFilter;
import dev.elistrr.optimizer.OptimizerConfig;
import dev.elistrr.optimizer.OptimizerDebug;
import dev.elistrr.optimizer.TextureQuality;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

@Mixin(targets = "bpz", remap = false)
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
        Class<?> bpz = Class.forName("bpz");
        Class<?> bqi = Class.forName("bqi");
        Class<?> bqd = Class.forName("bqd");
        fAnimated = bpz.getDeclaredField("e");
        fAnimated.setAccessible(true);
        fMipmap = bpz.getDeclaredField("j");
        fMipmap.setAccessible(true);
        mGetTexId = bpz.getMethod("b");
        mBindTex = bqi.getDeclaredMethod("b", int.class);
        mBindTex.setAccessible(true);
        mGetIconName = bqd.getMethod("g");
        mUpdateSprite = bqd.getMethod("j");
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
                OptimizerDebug.log("1.7.10 TextureMapMixin error: " + ex);
            }
            if (!cfg.terrainAnimated && !cfg.texturesAnimated) {
                ci.cancel();
            }
        }
    }
}