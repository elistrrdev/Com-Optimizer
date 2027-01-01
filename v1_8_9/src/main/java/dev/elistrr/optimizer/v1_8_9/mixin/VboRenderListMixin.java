package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.ChunkRegions;
import dev.elistrr.optimizer.ComModBridge;
import dev.elistrr.optimizer.OptimizerDebug;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.FloatBuffer;
import java.util.List;

@Mixin(targets = "bfy", remap = false)
public abstract class VboRenderListMixin implements ChunkRegions.Pointers {
    private static boolean optInit = false;
    private static boolean optFailed = false;
    private static Field fInitialized;
    private static Field fChunks;
    private static Field fViewX;
    private static Field fViewY;
    private static Field fViewZ;
    private static Field fArrayBufConst;
    private static Method mGetPos;
    private static Method mPosX;
    private static Method mPosY;
    private static Method mPosZ;
    private static Method mGetVbo;
    private static Method mBindVbo;
    private static Method mDrawVbo;
    private static Method mSetupPointers;
    private static Method mBindBuffer;
    private static Method mResetColor;

    private static final double OPT_SCALE = ChunkRegions.OVERLAP;
    private static final double OPT_SHIFT = 8.0 * (OPT_SCALE - 1.0);
    private static final FloatBuffer OPT_BASE = BufferUtils.createFloatBuffer(16);
    private static final FloatBuffer OPT_CHUNK = BufferUtils.createFloatBuffer(16);
    private static final double[] OPT_M = new double[16];

    @Override
    public void set() throws Throwable {
        mSetupPointers.invoke(this);
    }

    private static void ensureInit(Object self) throws Exception {
        if (optInit) {
            return;
        }
        Class<?> bfy = self.getClass();
        Class<?> bfh = bfy.getSuperclass();
        Class<?> bht = Class.forName("bht", false, bfy.getClassLoader());
        Class<?> cj = Class.forName("cj", false, bfy.getClassLoader());
        Class<?> bmt = Class.forName("bmt", false, bfy.getClassLoader());
        Class<?> bqs = Class.forName("bqs", false, bfy.getClassLoader());
        Class<?> bfl = Class.forName("bfl", false, bfy.getClassLoader());

        fInitialized = bfh.getDeclaredField("b");
        fInitialized.setAccessible(true);
        fChunks = bfh.getDeclaredField("a");
        fChunks.setAccessible(true);
        fViewX = bfh.getDeclaredField("c");
        fViewX.setAccessible(true);
        fViewY = bfh.getDeclaredField("d");
        fViewY.setAccessible(true);
        fViewZ = bfh.getDeclaredField("e");
        fViewZ.setAccessible(true);
        fArrayBufConst = bqs.getField("R");

        mGetPos = bht.getMethod("j");
        mPosX = cj.getMethod("n");
        mPosY = cj.getMethod("o");
        mPosZ = cj.getMethod("p");
        mGetVbo = bht.getMethod("b", int.class);
        mBindVbo = bmt.getMethod("a");
        mDrawVbo = bmt.getMethod("a", int.class);
        mSetupPointers = bfy.getDeclaredMethod("a");
        mSetupPointers.setAccessible(true);
        mBindBuffer = bqs.getMethod("g", int.class, int.class);
        mResetColor = bfl.getMethod("G");
        optInit = true;
        OptimizerDebug.log("1.8.9 Render Regions ready");
    }

    @Inject(method = "a(Ladf;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void optRenderRegions(@Coerce Object layer, CallbackInfo ci) {
        if (!ChunkRegions.active() && (optFailed || !ComModBridge.renderRegions())) {
            return;
        }
        try {
            ensureInit(this);
            if (!fInitialized.getBoolean(this)) {
                ci.cancel();
                return;
            }
            @SuppressWarnings("unchecked")
            List<Object> chunks = (List<Object>) fChunks.get(this);
            int n = chunks.size();
            if (n == 0) {
                ci.cancel();
                return;
            }
            int ordinal = ((Enum<?>) layer).ordinal();
            double vx = fViewX.getDouble(this);
            double vy = fViewY.getDouble(this);
            double vz = fViewZ.getDouble(this);

            if (ChunkRegions.active()) {
                try {
                    ChunkRegions.draw(chunks, ordinal, vx, vy, vz, this);
                } catch (Throwable ex) {
                    ChunkRegions.fail(ex);
                }
                mResetColor.invoke(null);
                chunks.clear();
                ci.cancel();
                return;
            }

            OPT_BASE.clear();
            GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, OPT_BASE);
            for (int i = 0; i < 16; i++) {
                OPT_M[i] = OPT_BASE.get(i);
            }
            for (int i = 0; i < 12; i++) {
                OPT_CHUNK.put(i, (float) (OPT_M[i] * OPT_SCALE));
            }
            GL11.glPushMatrix();
            try {
                for (int i = 0; i < n; i++) {
                    Object chunk = chunks.get(i);
                    Object pos = mGetPos.invoke(chunk);
                    double tx = ((Integer) mPosX.invoke(pos)).intValue() - vx - OPT_SHIFT;
                    double ty = ((Integer) mPosY.invoke(pos)).intValue() - vy - OPT_SHIFT;
                    double tz = ((Integer) mPosZ.invoke(pos)).intValue() - vz - OPT_SHIFT;
                    for (int r = 0; r < 4; r++) {
                        OPT_CHUNK.put(12 + r, (float) (OPT_M[r] * tx + OPT_M[4 + r] * ty + OPT_M[8 + r] * tz + OPT_M[12 + r]));
                    }
                    GL11.glLoadMatrix(OPT_CHUNK);
                    Object vbo = mGetVbo.invoke(chunk, Integer.valueOf(ordinal));
                    mBindVbo.invoke(vbo);
                    mSetupPointers.invoke(this);
                    mDrawVbo.invoke(vbo, Integer.valueOf(7));
                }
            } finally {
                GL11.glPopMatrix();
            }

            mBindBuffer.invoke(null, Integer.valueOf(fArrayBufConst.getInt(null)), Integer.valueOf(0));
            mResetColor.invoke(null);
            chunks.clear();
            ci.cancel();
        } catch (Throwable ex) {
            optFailed = true;
            OptimizerDebug.log("1.8.9 Render Regions fallback: " + ex);
        }
    }
}