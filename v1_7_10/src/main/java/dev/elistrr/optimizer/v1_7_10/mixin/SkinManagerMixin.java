package dev.elistrr.optimizer.v1_7_10.mixin;

import dev.elistrr.optimizer.OptimizerDebug;
import dev.elistrr.optimizer.v1_7_10.SkinModelTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Method;

@Mixin(targets = "brj", remap = false)
public abstract class SkinManagerMixin {
    private static boolean optInit = false;
    private static Method mGetHash;
    private static Method mGetMeta;

    private static void ensureInit(@Coerce Object tex) throws Exception {
        if (optInit) {
            return;
        }
        Class<?> cls = tex.getClass();
        mGetHash = cls.getMethod("getHash");
        mGetMeta = cls.getMethod("getMetadata", String.class);
        optInit = true;
    }

    @Inject(
        method = "a(Lcom/mojang/authlib/minecraft/MinecraftProfileTexture;Lcom/mojang/authlib/minecraft/MinecraftProfileTexture$Type;Lbro;)Lbqx;",
        at = @At("HEAD"),
        remap = false
    )
    private void optCaptureSkinModel(@Coerce Object texture, @Coerce Object type, @Coerce Object callback, CallbackInfoReturnable<Object> cir) {
        if (texture == null || type == null) {
            return;
        }
        try {
            if (!(type instanceof Enum) || !"SKIN".equals(((Enum<?>) type).name())) {
                return;
            }
            ensureInit(texture);
            String hash = (String) mGetHash.invoke(texture);
            String model = (String) mGetMeta.invoke(texture, "model");
            if (hash != null && !hash.isEmpty()) {
                String locStr = "skins/" + hash;
                if ("slim".equals(model)) {
                    if (SkinModelTracker.setMetaSlim(locStr, true)) {
                        OptimizerDebug.log("1.7.10 skin meta slim=true loc=" + locStr);
                    }
                } else if ("default".equals(model)) {
                    SkinModelTracker.setMetaSlim(locStr, false);
                }
            }
        } catch (Throwable ex) {
            OptimizerDebug.log("1.7.10 skin meta error: " + ex);
        }
    }
}