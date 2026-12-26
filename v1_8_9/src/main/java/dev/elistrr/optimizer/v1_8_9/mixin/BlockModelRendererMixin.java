package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.NaturalTexturesManager;
import dev.elistrr.optimizer.OptimizerConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Method;
import java.util.List;

@Mixin(targets = "bgf", remap = false)
public abstract class BlockModelRendererMixin {
    private static final ThreadLocal<int[][]> SAVED_UV = new ThreadLocal<int[][]>();
    private static boolean optInit = false;
    private static Method mPosX;
    private static Method mPosY;
    private static Method mPosZ;
    private static Method mBlockName;
    private static Method mQuadData;
    private static Method mQuadFace;

    private static void ensureInit() throws Exception {
        if (optInit) {
            return;
        }
        Class<?> cj = Class.forName("cj");
        Class<?> df = Class.forName("df");
        Class<?> afh = Class.forName("afh");
        Class<?> bgg = Class.forName("bgg");
        mPosX = df.getMethod("n");
        mPosY = df.getMethod("o");
        mPosZ = df.getMethod("p");
        mBlockName = afh.getMethod("a");
        mQuadData = bgg.getMethod("a");
        mQuadFace = bgg.getMethod("d");
        optInit = true;
    }

    @Inject(
        method = "a(Ladq;Lafh;Lcj;Lcq;IZLbfd;Ljava/util/List;Ljava/util/BitSet;)V",
        at = @At("HEAD"),
        remap = false
    )
    private void optNaturalFlatPre(@Coerce Object world, @Coerce Object block, @Coerce Object pos, @Coerce Object face, int brightness, boolean ownBrightness, @Coerce Object buf, @Coerce List<?> quads, @Coerce Object bits, CallbackInfo ci) {
        if (!OptimizerConfig.get().naturalTextures || quads == null || quads.isEmpty()) {
            return;
        }
        try {
            ensureInit();
            String raw = (String) mBlockName.invoke(block);
            if (raw == null) {
                return;
            }
            String key = raw.toLowerCase().replace("tile.", "");
            int x = ((Integer) mPosX.invoke(pos)).intValue();
            int y = ((Integer) mPosY.invoke(pos)).intValue();
            int z = ((Integer) mPosZ.invoke(pos)).intValue();
            int f = face != null ? ((Enum<?>) face).ordinal() : 0;
            int tx = NaturalTexturesManager.getTransform(key, x, y, z, f);
            if (tx == 0) {
                return;
            }
            int[][] saved = new int[quads.size()][];
            for (int i = 0; i < quads.size(); i++) {
                int[] data = (int[]) mQuadData.invoke(quads.get(i));
                if (data != null && data.length >= 28) {
                    int step = data.length / 4;
                    int[] uv = new int[8];
                    for (int v = 0; v < 4; v++) {
                        uv[v * 2] = data[v * step + 4];
                        uv[v * 2 + 1] = data[v * step + 5];
                    }
                    saved[i] = uv;
                    NaturalTexturesManager.applyUvToQuad(data, tx);
                }
            }
            SAVED_UV.set(saved);
        } catch (Throwable ignored) {
        }
    }

    @Inject(
        method = "a(Ladq;Lafh;Lcj;Lcq;IZLbfd;Ljava/util/List;Ljava/util/BitSet;)V",
        at = @At("RETURN"),
        remap = false
    )
    private void optNaturalFlatPost(@Coerce Object world, @Coerce Object block, @Coerce Object pos, @Coerce Object face, int brightness, boolean ownBrightness, @Coerce Object buf, @Coerce List<?> quads, @Coerce Object bits, CallbackInfo ci) {
        int[][] saved = SAVED_UV.get();
        if (saved == null) {
            return;
        }
        SAVED_UV.remove();
        try {
            for (int i = 0; i < saved.length && i < quads.size(); i++) {
                int[] uv = saved[i];
                if (uv == null) {
                    continue;
                }
                int[] data = (int[]) mQuadData.invoke(quads.get(i));
                int step = data.length / 4;
                for (int v = 0; v < 4; v++) {
                    data[v * step + 4] = uv[v * 2];
                    data[v * step + 5] = uv[v * 2 + 1];
                }
            }
        } catch (Throwable ignored) {
        }
    }

    @Inject(
        method = "a(Ladq;Lafh;Lcj;Lbfd;Ljava/util/List;[FLjava/util/BitSet;Lbgf$b;)V",
        at = @At("HEAD"),
        remap = false
    )
    private void optNaturalAoPre(@Coerce Object world, @Coerce Object block, @Coerce Object pos, @Coerce Object buf, @Coerce List<?> quads, float[] bounds, @Coerce Object bits, @Coerce Object aoFace, CallbackInfo ci) {
        if (!OptimizerConfig.get().naturalTextures || quads == null || quads.isEmpty()) {
            return;
        }
        try {
            ensureInit();
            String raw = (String) mBlockName.invoke(block);
            if (raw == null) {
                return;
            }
            String key = raw.toLowerCase().replace("tile.", "");
            int x = ((Integer) mPosX.invoke(pos)).intValue();
            int y = ((Integer) mPosY.invoke(pos)).intValue();
            int z = ((Integer) mPosZ.invoke(pos)).intValue();
            int[][] saved = new int[quads.size()][];
            boolean any = false;
            for (int i = 0; i < quads.size(); i++) {
                Object q = quads.get(i);
                Object face = mQuadFace.invoke(q);
                int f = face != null ? ((Enum<?>) face).ordinal() : 0;
                int tx = NaturalTexturesManager.getTransform(key, x, y, z, f);
                if (tx == 0) {
                    continue;
                }
                int[] data = (int[]) mQuadData.invoke(q);
                if (data != null && data.length >= 28) {
                    int step = data.length / 4;
                    int[] uv = new int[8];
                    for (int v = 0; v < 4; v++) {
                        uv[v * 2] = data[v * step + 4];
                        uv[v * 2 + 1] = data[v * step + 5];
                    }
                    saved[i] = uv;
                    NaturalTexturesManager.applyUvToQuad(data, tx);
                    any = true;
                }
            }
            if (any) {
                SAVED_UV.set(saved);
            }
        } catch (Throwable ignored) {
        }
    }

    @Inject(
        method = "a(Ladq;Lafh;Lcj;Lbfd;Ljava/util/List;[FLjava/util/BitSet;Lbgf$b;)V",
        at = @At("RETURN"),
        remap = false
    )
    private void optNaturalAoPost(@Coerce Object world, @Coerce Object block, @Coerce Object pos, @Coerce Object buf, @Coerce List<?> quads, float[] bounds, @Coerce Object bits, @Coerce Object aoFace, CallbackInfo ci) {
        int[][] saved = SAVED_UV.get();
        if (saved == null) {
            return;
        }
        SAVED_UV.remove();
        try {
            for (int i = 0; i < saved.length && i < quads.size(); i++) {
                int[] uv = saved[i];
                if (uv == null) {
                    continue;
                }
                int[] data = (int[]) mQuadData.invoke(quads.get(i));
                int step = data.length / 4;
                for (int v = 0; v < 4; v++) {
                    data[v * step + 4] = uv[v * 2];
                    data[v * step + 5] = uv[v * 2 + 1];
                }
            }
        } catch (Throwable ignored) {
        }
    }
}