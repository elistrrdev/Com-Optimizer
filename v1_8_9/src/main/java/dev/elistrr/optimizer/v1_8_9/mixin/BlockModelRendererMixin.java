package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.v1_8_9.BlockQuads;
import java.lang.reflect.Method;
import java.util.BitSet;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "bgf", remap = false)
public abstract class BlockModelRendererMixin {
    private static Method optFlat;
    private static Method optSmooth;

    private static void ensureInit() throws Exception {
        if (optSmooth != null) {
            return;
        }
        Class<?> bgf = Class.forName("bgf");
        Class<?> adq = Class.forName("adq");
        Class<?> afh = Class.forName("afh");
        Class<?> cj = Class.forName("cj");
        Class<?> bfd = Class.forName("bfd");
        Method flat = bgf.getDeclaredMethod("a", adq, afh, cj, Class.forName("cq"), int.class, boolean.class, bfd, List.class, BitSet.class);
        flat.setAccessible(true);
        Method smooth = bgf.getDeclaredMethod("a", adq, afh, cj, bfd, List.class, float[].class, BitSet.class, Class.forName("bgf$b"));
        smooth.setAccessible(true);
        optFlat = flat;
        optSmooth = smooth;
    }

    @Inject(
        method = "a(Ladq;Lafh;Lcj;Lcq;IZLbfd;Ljava/util/List;Ljava/util/BitSet;)V",
        at = @At("HEAD"),
        cancellable = true,
        remap = false
    )
    private void optFlatQuads(@Coerce Object world, @Coerce Object block, @Coerce Object pos, @Coerce Object face, int brightness, boolean ownBrightness, @Coerce Object buf, @Coerce List<?> quads, @Coerce Object bits, CallbackInfo ci) {
        List<?> changed = BlockQuads.transform(quads, world, pos);
        if (changed == quads) {
            return;
        }
        try {
            ensureInit();
            ci.cancel();
            optFlat.invoke(this, world, block, pos, face, Integer.valueOf(brightness), Boolean.valueOf(ownBrightness), buf, changed, bits);
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    @Inject(
        method = "a(Ladq;Lafh;Lcj;Lbfd;Ljava/util/List;[FLjava/util/BitSet;Lbgf$b;)V",
        at = @At("HEAD"),
        cancellable = true,
        remap = false
    )
    private void optSmoothQuads(@Coerce Object world, @Coerce Object block, @Coerce Object pos, @Coerce Object buf, @Coerce List<?> quads, float[] bounds, @Coerce Object bits, @Coerce Object aoFace, CallbackInfo ci) {
        List<?> changed = BlockQuads.transform(quads, world, pos);
        if (changed == quads) {
            return;
        }
        try {
            ensureInit();
            ci.cancel();
            optSmooth.invoke(this, world, block, pos, buf, changed, bounds, bits, aoFace);
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }
}