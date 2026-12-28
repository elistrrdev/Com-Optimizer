package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.OptimizerDebug;
import dev.elistrr.optimizer.v1_8_9.SnowLayer;
import java.lang.reflect.Method;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "bgd", remap = false)
public abstract class BlockRendererDispatcherMixin {
    private static Method optShapes;
    private static Method optModel;
    private static Method optRenderer;
    private static Method optRender;
    private static boolean optErrorLogged;

    @Inject(method = "a(Lalz;Lcj;Ladq;Lbfd;)Z", at = @At("RETURN"), cancellable = true, remap = false)
    private void optBetterSnow(@Coerce Object state, @Coerce Object pos, @Coerce Object world, @Coerce Object buf, CallbackInfoReturnable<Boolean> cir) {
        try {
            Object snow = SnowLayer.stateFor(state, pos, world);
            if (snow == null) {
                return;
            }
            if (optRender == null) {
                Class<?> bgd = Class.forName("bgd");
                optShapes = bgd.getMethod("a");
                optRenderer = bgd.getMethod("b");
                optModel = Class.forName("bgc").getMethod("b", Class.forName("alz"));
                optRender = Class.forName("bgf").getMethod("a", Class.forName("adq"), Class.forName("boq"), Class.forName("alz"), Class.forName("cj"), Class.forName("bfd"), boolean.class);
            }
            boolean drawn = ((Boolean) optRender.invoke(optRenderer.invoke(this), world, optModel.invoke(optShapes.invoke(this), snow), snow, pos, buf, Boolean.TRUE)).booleanValue();
            if (drawn && !cir.getReturnValue().booleanValue()) {
                cir.setReturnValue(Boolean.TRUE);
            }
        } catch (Throwable ex) {
            if (!optErrorLogged) {
                optErrorLogged = true;
                OptimizerDebug.log("1.8.9 better snow error: " + ex);
            }
        }
    }
}