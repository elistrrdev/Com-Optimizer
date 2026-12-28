package dev.elistrr.optimizer.v1_7_10.mixin;

import dev.elistrr.optimizer.AtlasTiles;
import java.lang.reflect.Method;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "brg", remap = false)
public abstract class ResourceManagerMixin {
    private static Method optPath;

    @Inject(method = "a(Lbqx;)Lbqw;", at = @At("HEAD"), cancellable = true, remap = false)
    private void optGeneratedTile(@Coerce Object location, CallbackInfoReturnable<Object> cir) {
        try {
            if (optPath == null) {
                optPath = Class.forName("bqx").getMethod("a");
            }
            if (AtlasTiles.isGenerated((String) optPath.invoke(location))) {
                Object resource = AtlasTiles.resource(Class.forName("bqw"), location);
                if (resource != null) {
                    cir.setReturnValue(resource);
                }
            }
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }
}