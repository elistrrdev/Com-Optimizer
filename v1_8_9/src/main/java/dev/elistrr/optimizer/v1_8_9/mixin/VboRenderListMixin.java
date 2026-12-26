package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.ComModBridge;
import dev.elistrr.optimizer.OptimizerDebug;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Mixin(targets = "bfy", remap = false)
public abstract class VboRenderListMixin {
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
    private static Method mMultMatrix;
    private static Method mBindVbo;
    private static Method mDrawVbo;
    private static Method mSetupPointers;
    private static Method mBindBuffer;
    private static Method mResetColor;

    private final Map<Long, List<Object>> optRegions = new HashMap<Long, List<Object>>();
    private final List<List<Object>> optPool = new ArrayList<List<Object>>();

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
        mMultMatrix = bht.getMethod("f");
        mBindVbo = bmt.getMethod("a");
        mDrawVbo = bmt.getMethod("a", int.class);
        mSetupPointers = bfy.getDeclaredMethod("a");
        mSetupPointers.setAccessible(true);
        mBindBuffer = bqs.getMethod("g", int.class, int.class);
        mResetColor = bfl.getMethod("G");
        optInit = true;
        OptimizerDebug.log("1.8.9 Render Regions active (VboRenderList batched)");
    }

    @Inject(method = "a(Ladf;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void optRenderRegions(@Coerce Object layer, CallbackInfo ci) {
        if (optFailed || !ComModBridge.renderRegions()) {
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

            int poolIdx = 0;
            for (int i = 0; i < n; i++) {
                Object chunk = chunks.get(i);
                Object pos = mGetPos.invoke(chunk);
                int cx = ((Integer) mPosX.invoke(pos)).intValue();
                int cz = ((Integer) mPosZ.invoke(pos)).intValue();
                long key = (((long) (cx >> 8)) << 32) | ((long) (cz >> 8) & 0xFFFFFFFFL);
                Long boxed = Long.valueOf(key);
                List<Object> bucket = optRegions.get(boxed);
                if (bucket == null) {
                    if (poolIdx < optPool.size()) {
                        bucket = optPool.get(poolIdx++);
                        bucket.clear();
                    } else {
                        bucket = new ArrayList<Object>(32);
                        optPool.add(bucket);
                        poolIdx++;
                    }
                    optRegions.put(boxed, bucket);
                }
                bucket.add(chunk);
            }

            for (List<Object> bucket : optRegions.values()) {
                int bn = bucket.size();
                if (bn == 0) {
                    continue;
                }
                GL11.glPushMatrix();
                float curX = 0.0f;
                float curY = 0.0f;
                float curZ = 0.0f;
                for (int i = 0; i < bn; i++) {
                    Object chunk = bucket.get(i);
                    Object pos = mGetPos.invoke(chunk);
                    float tx = (float) (((Integer) mPosX.invoke(pos)).intValue() - vx);
                    float ty = (float) (((Integer) mPosY.invoke(pos)).intValue() - vy);
                    float tz = (float) (((Integer) mPosZ.invoke(pos)).intValue() - vz);
                    GL11.glTranslatef(tx - curX, ty - curY, tz - curZ);
                    curX = tx;
                    curY = ty;
                    curZ = tz;
                    mMultMatrix.invoke(chunk);
                    Object vbo = mGetVbo.invoke(chunk, Integer.valueOf(ordinal));
                    mBindVbo.invoke(vbo);
                    mSetupPointers.invoke(this);
                    mDrawVbo.invoke(vbo, Integer.valueOf(7));
                }
                GL11.glPopMatrix();
                bucket.clear();
            }
            optRegions.clear();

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