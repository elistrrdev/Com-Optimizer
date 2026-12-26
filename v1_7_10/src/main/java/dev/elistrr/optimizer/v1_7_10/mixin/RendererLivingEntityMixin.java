package dev.elistrr.optimizer.v1_7_10.mixin;

import dev.elistrr.optimizer.EmissiveTexturesManager;
import dev.elistrr.optimizer.OptimizerConfig;
import dev.elistrr.optimizer.RandomEntitiesManager;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

@Mixin(targets = "boh", remap = false)
public abstract class RendererLivingEntityMixin {
    private static final ThreadLocal<Boolean> IN_EMISSIVE = new ThreadLocal<Boolean>();
    private static boolean optInit = false;
    private static Method mGetUuid;
    private static Field fMainModel;
    private static Method mModelRender;
    private static Method mBindTex;
    private static Constructor<?> cResLoc;
    private static Method mSetLightmap;
    private static int lightmapTexUnit;

    private static void ensureInit() throws Exception {
        if (optInit) {
            return;
        }
        Class<?> sa = Class.forName("sa");
        Class<?> boh = Class.forName("boh");
        Class<?> bno = Class.forName("bno");
        Class<?> bhr = Class.forName("bhr");
        Class<?> bqx = Class.forName("bqx");
        Class<?> buu = Class.forName("buu");
        mGetUuid = sa.getMethod("aB");
        fMainModel = boh.getDeclaredField("i");
        fMainModel.setAccessible(true);
        mModelRender = bhr.getMethod("a", sa, float.class, float.class, float.class, float.class, float.class, float.class);
        mBindTex = bno.getDeclaredMethod("a", bqx);
        mBindTex.setAccessible(true);
        cResLoc = bqx.getConstructor(String.class);
        mSetLightmap = buu.getMethod("a", int.class, float.class, float.class);
        lightmapTexUnit = buu.getField("c").getInt(null);
        optInit = true;
    }

    @Inject(method = "a(Lsv;DDDFF)V", at = @At("HEAD"), remap = false)
    private void optRandomEntityStart(@Coerce Object entity, double x, double y, double z, float yaw, float partialTicks, CallbackInfo ci) {
        EmissiveTexturesManager.clearLast();
        if (!OptimizerConfig.get().randomEntities || entity == null) {
            return;
        }
        try {
            ensureInit();
            Object uuid = mGetUuid.invoke(entity);
            int hash = uuid != null ? uuid.hashCode() : System.identityHashCode(entity);
            RandomEntitiesManager.setCurrentEntityHash(hash);
        } catch (Throwable ignored) {
        }
    }

    @Inject(method = "a(Lsv;DDDFF)V", at = @At("RETURN"), remap = false)
    private void optRandomEntityEnd(@Coerce Object entity, double x, double y, double z, float yaw, float partialTicks, CallbackInfo ci) {
        RandomEntitiesManager.clearCurrentEntity();
        EmissiveTexturesManager.clearLast();
    }

    @Inject(method = "a(Lsv;FFFFFF)V", at = @At("RETURN"), remap = false)
    private void optEmissiveOverlay(@Coerce Object entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale, CallbackInfo ci) {
        if (!OptimizerConfig.get().emissiveTextures || Boolean.TRUE.equals(IN_EMISSIVE.get())) {
            return;
        }
        String emissivePath = EmissiveTexturesManager.consumeLastEmissive();
        if (emissivePath == null) {
            return;
        }
        try {
            ensureInit();
            Object model = fMainModel.get(this);
            if (model == null) {
                return;
            }
            IN_EMISSIVE.set(Boolean.TRUE);
            try {
                mBindTex.invoke(this, cResLoc.newInstance(emissivePath));
                GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_LIGHTING_BIT | GL11.GL_CURRENT_BIT);
                GL11.glEnable(GL11.GL_BLEND);
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
                GL11.glEnable(GL11.GL_ALPHA_TEST);
                GL11.glAlphaFunc(GL11.GL_GREATER, 0.0039f);
                GL11.glDisable(GL11.GL_LIGHTING);
                GL11.glDepthMask(false);
                GL11.glColor4f(1.0f, 1.0f, 1.0f, 1.0f);
                mSetLightmap.invoke(null, Integer.valueOf(lightmapTexUnit), Float.valueOf(240.0f), Float.valueOf(240.0f));
                mModelRender.invoke(model, entity, Float.valueOf(limbSwing), Float.valueOf(limbSwingAmount), Float.valueOf(ageInTicks), Float.valueOf(netHeadYaw), Float.valueOf(headPitch), Float.valueOf(scale));
                GL11.glDepthMask(true);
                GL11.glPopAttrib();
            } finally {
                IN_EMISSIVE.remove();
            }
        } catch (Throwable ignored) {
        }
    }
}