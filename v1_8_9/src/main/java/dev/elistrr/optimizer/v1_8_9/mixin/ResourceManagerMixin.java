package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.AtlasTiles;
import java.lang.reflect.Method;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "bnn", remap = false)
public abstract class ResourceManagerMixin {
    private static Method optPath;

    @Inject(method = "a(Ljy;)Lbnh;", at = @At("HEAD"), cancellable = true, remap = false)
    private void optGeneratedTile(@Coerce Object location, CallbackInfoReturnable<Object> cir) {
        try {
            if (optPath == null) {
                optPath = Class.forName("jy").getMethod("a");
            }
            if (AtlasTiles.isGenerated((String) optPath.invoke(location))) {
                Object resource = AtlasTiles.resource(Class.forName("bnh"), location);
                if (resource != null) {
                    cir.setReturnValue(resource);
                }
            }
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }
}