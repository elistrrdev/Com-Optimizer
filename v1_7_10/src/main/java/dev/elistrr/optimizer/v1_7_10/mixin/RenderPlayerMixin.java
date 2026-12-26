package dev.elistrr.optimizer.v1_7_10.mixin;

import dev.elistrr.optimizer.OptimizerDebug;
import dev.elistrr.optimizer.v1_7_10.SkinModelTracker;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;

@Mixin(targets = "bop", remap = false)
public abstract class RenderPlayerMixin {
    private static final Set<String> LOGGED_ERRORS = new HashSet<String>();

    private boolean optInit = false;
    private Field fMainModel;
    private Field fBipedMain;
    private Field fOnGround;
    private Field fRightArm;
    private Method mGetSkin;
    private Method mSetRotAngles;
    private Method mRenderBox;
    private Class<?> optBhmCls;

    private Object optClassic64;
    private Object optSlim64;
    private Object optSavedMain;
    private Object optSavedBiped;
    private boolean optSwapped = false;

    private static void logOnce(String tag, Throwable ex, String extra) {
        String key = tag + ":" + ex.getClass().getName() + ":" + ex.getMessage();
        if (LOGGED_ERRORS.add(key)) {
            OptimizerDebug.log(tag + ": " + ex + (extra != null ? " [" + extra + "]" : ""));
        }
    }

    private void ensureInit(Object player) throws Exception {
        if (optInit) {
            return;
        }
        Class<?> bopCls = this.getClass();
        Class<?> bohCls = bopCls.getSuperclass();
        fMainModel = bohCls.getDeclaredField("i");
        fMainModel.setAccessible(true);
        fBipedMain = bopCls.getDeclaredField("f");
        fBipedMain.setAccessible(true);
        Object existing = fBipedMain.get(this);
        optBhmCls = existing.getClass();
        fOnGround = optBhmCls.getField("p");
        fOnGround.setAccessible(true);
        fRightArm = optBhmCls.getField("f");
        fRightArm.setAccessible(true);
        Class<?> bixCls = fRightArm.getType();
        Class<?> entCls = player.getClass();
        while (entCls != null && !"sa".equals(entCls.getName())) {
            entCls = entCls.getSuperclass();
        }
        if (entCls == null) {
            entCls = Class.forName("sa", false, optBhmCls.getClassLoader());
        }
        Class<?> blgCls = player.getClass();
        while (blgCls != null && !"blg".equals(blgCls.getName())) {
            blgCls = blgCls.getSuperclass();
        }
        if (blgCls == null) {
            blgCls = Class.forName("blg", false, optBhmCls.getClassLoader());
        }
        mGetSkin = blgCls.getMethod("r");
        mSetRotAngles = optBhmCls.getMethod("a", float.class, float.class, float.class, float.class, float.class, float.class, entCls);
        mRenderBox = bixCls.getMethod("a", float.class);
        optInit = true;
        OptimizerDebug.log("1.7.10 RenderPlayerMixin ready bhm=" + optBhmCls.getName() + " cl=" + optBhmCls.getClassLoader());
    }

    private Object pickModel(Object player) {
        try {
            Object loc = mGetSkin.invoke(player);
            if (loc == null) {
                return null;
            }
            String locStr = loc.toString();
            if (!SkinModelTracker.isConverted64(locStr)) {
                return null;
            }
            boolean slim = SkinModelTracker.isSlim(locStr);
            if (slim) {
                if (optSlim64 == null) {
                    optSlim64 = SkinModelTracker.createPlayerModel(optBhmCls, true);
                    OptimizerDebug.log("1.7.10 created slim 64x64 player model");
                }
                return optSlim64;
            }
            if (optClassic64 == null) {
                optClassic64 = SkinModelTracker.createPlayerModel(optBhmCls, false);
                OptimizerDebug.log("1.7.10 created classic 64x64 player model");
            }
            return optClassic64;
        } catch (Throwable ex) {
            logOnce("1.7.10 player model error", ex, "bhmCls=" + optBhmCls);
            return null;
        }
    }

    @Inject(method = "a(Lblg;DDDFF)V", at = @At("HEAD"), remap = false)
    private void optSwapPlayerModelPre(@Coerce Object player, double x, double y, double z, float yaw, float partialTicks, CallbackInfo ci) {
        try {
            ensureInit(player);
            Object model = pickModel(player);
            if (model != null) {
                optSavedMain = fMainModel.get(this);
                optSavedBiped = fBipedMain.get(this);
                fMainModel.set(this, model);
                fBipedMain.set(this, model);
                optSwapped = true;
            }
        } catch (Throwable ex) {
            String extra = "mainField=" + (fMainModel != null ? fMainModel.getType().getName() + "@" + fMainModel.getDeclaringClass().getClassLoader() : "null");
            logOnce("1.7.10 player swap error", ex, extra);
        }
    }

    @Inject(method = "a(Lblg;DDDFF)V", at = @At("RETURN"), remap = false)
    private void optSwapPlayerModelPost(@Coerce Object player, double x, double y, double z, float yaw, float partialTicks, CallbackInfo ci) {
        if (!optSwapped) {
            return;
        }
        optSwapped = false;
        try {
            fMainModel.set(this, optSavedMain);
            fBipedMain.set(this, optSavedBiped);
        } catch (Throwable ex) {
            logOnce("1.7.10 player restore error", ex, null);
        }
    }

    @Inject(method = "a(Lyz;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void optRenderFirstPersonArm(@Coerce Object player, CallbackInfo ci) {
        try {
            ensureInit(player);
            Object model = pickModel(player);
            if (model == null) {
                return;
            }
            GL11.glColor3f(1.0f, 1.0f, 1.0f);
            fOnGround.setFloat(model, 0.0f);
            mSetRotAngles.invoke(model, Float.valueOf(0.0f), Float.valueOf(0.0f), Float.valueOf(0.0f), Float.valueOf(0.0f), Float.valueOf(0.0f), Float.valueOf(0.0625f), player);
            boolean alphaWasEnabled = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);
            if (!alphaWasEnabled) {
                GL11.glEnable(GL11.GL_ALPHA_TEST);
            }
            try {
                Object rightArm = fRightArm.get(model);
                mRenderBox.invoke(rightArm, Float.valueOf(0.0625f));
            } finally {
                if (!alphaWasEnabled) {
                    GL11.glDisable(GL11.GL_ALPHA_TEST);
                }
            }
            ci.cancel();
        } catch (Throwable ex) {
            String extra = "pDeclCL=" + (fOnGround != null ? String.valueOf(fOnGround.getDeclaringClass().getClassLoader()) : "null")
                + " optBhmCL=" + (optBhmCls != null ? String.valueOf(optBhmCls.getClassLoader()) : "null");
            logOnce("1.7.10 first-person arm error", ex, extra);
        }
    }
}