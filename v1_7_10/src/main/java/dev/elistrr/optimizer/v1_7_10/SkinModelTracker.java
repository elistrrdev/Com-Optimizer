package dev.elistrr.optimizer.v1_7_10;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class SkinModelTracker {
    private static final Map<String, Boolean> META_SLIM = new ConcurrentHashMap<String, Boolean>();
    private static final Map<String, Boolean> IMG_SLIM = new ConcurrentHashMap<String, Boolean>();
    private static final Set<String> SKIN_64 = ConcurrentHashMap.newKeySet();
    private static final ThreadLocal<String> PARSING_LOC = new ThreadLocal<String>();

    private static Class<?> cachedBhmCls;
    private static Constructor<?> cModelBiped;
    private static Constructor<?> cModelRenderer;
    private static Field fBody;
    private static Field fRightArm;
    private static Field fLeftArm;
    private static Field fRightLeg;
    private static Field fLeftLeg;
    private static Field fCloak;
    private static Field fEars;
    private static Field fMirror;
    private static Method mAddBox;
    private static Method mSetRotPt;
    private static Method mAddChild;
    private static Method mSetTexSize;

    private SkinModelTracker() {
    }

    public static String normalize(String locStr) {
        if (locStr == null) {
            return null;
        }
        int colon = locStr.indexOf(':');
        if (colon >= 0) {
            return locStr.substring(colon + 1);
        }
        return locStr;
    }

    public static void beginParse(String locStr) {
        if (locStr != null) {
            PARSING_LOC.set(normalize(locStr));
        }
    }

    public static void endParse() {
        PARSING_LOC.remove();
    }

    public static String currentParseLoc() {
        return PARSING_LOC.get();
    }

    public static void setMetaSlim(String locStr, boolean slim) {
        String key = normalize(locStr);
        if (key != null && !key.isEmpty()) {
            META_SLIM.put(key, Boolean.valueOf(slim));
        }
    }

    public static void setImgResult(String locStr, boolean converted64, Boolean detectedSlim) {
        String key = normalize(locStr);
        if (key == null || key.isEmpty()) {
            return;
        }
        if (converted64) {
            SKIN_64.add(key);
        }
        if (detectedSlim != null) {
            IMG_SLIM.put(key, detectedSlim);
        }
    }

    public static boolean isConverted64(String locStr) {
        String key = normalize(locStr);
        return key != null && SKIN_64.contains(key);
    }

    public static boolean isSlim(String locStr) {
        String key = normalize(locStr);
        if (key == null || key.isEmpty()) {
            return false;
        }
        Boolean meta = META_SLIM.get(key);
        if (meta != null) {
            return meta.booleanValue();
        }
        Boolean img = IMG_SLIM.get(key);
        return img != null && img.booleanValue();
    }

    private static void ensureRefl(Class<?> bhmCls) throws Exception {
        if (cachedBhmCls == bhmCls) {
            return;
        }
        Class<?> bhrCls = bhmCls.getSuperclass();
        fBody = bhmCls.getField("e");
        fRightArm = bhmCls.getField("f");
        fLeftArm = bhmCls.getField("g");
        fRightLeg = bhmCls.getField("h");
        fLeftLeg = bhmCls.getField("i");
        fCloak = bhmCls.getField("k");
        fEars = bhmCls.getField("j");
        Class<?> bixCls = fBody.getType();
        cModelBiped = bhmCls.getConstructor(float.class, float.class, int.class, int.class);
        cModelRenderer = bixCls.getConstructor(bhrCls, int.class, int.class);
        fMirror = bixCls.getField("i");
        mAddBox = bixCls.getMethod("a", float.class, float.class, float.class, int.class, int.class, int.class, float.class);
        mSetRotPt = bixCls.getMethod("a", float.class, float.class, float.class);
        mAddChild = bixCls.getMethod("a", bixCls);
        mSetTexSize = bixCls.getMethod("b", int.class, int.class);
        cachedBhmCls = bhmCls;
    }

    private static Object makePartSized(Object model, int texW, int texH, int u, int v, float ox, float oy, float oz, int w, int h, int d, float scale, float px, float py, float pz) throws Exception {
        Object box = cModelRenderer.newInstance(model, Integer.valueOf(u), Integer.valueOf(v));
        mSetTexSize.invoke(box, Integer.valueOf(texW), Integer.valueOf(texH));
        fMirror.setBoolean(box, false);
        mAddBox.invoke(box, Float.valueOf(ox), Float.valueOf(oy), Float.valueOf(oz), Integer.valueOf(w), Integer.valueOf(h), Integer.valueOf(d), Float.valueOf(scale));
        mSetRotPt.invoke(box, Float.valueOf(px), Float.valueOf(py), Float.valueOf(pz));
        return box;
    }

    private static Object makePart(Object model, int u, int v, float ox, float oy, float oz, int w, int h, int d, float scale, float px, float py, float pz) throws Exception {
        return makePartSized(model, 64, 64, u, v, ox, oy, oz, w, h, d, scale, px, py, pz);
    }

    public static Object createPlayerModel(Class<?> bhmCls, boolean slim) throws Exception {
        ensureRefl(bhmCls);
        Object model = cModelBiped.newInstance(Float.valueOf(0.0f), Float.valueOf(0.0f), Integer.valueOf(64), Integer.valueOf(64));

        Object cloak = makePartSized(model, 64, 32, 0, 0, -5.0f, 0.0f, -1.0f, 10, 16, 1, 0.0f, 0.0f, 0.0f, 0.0f);
        fCloak.set(model, cloak);
        Object ears = makePartSized(model, 64, 32, 24, 0, -3.0f, -6.0f, -1.0f, 6, 6, 1, 0.0f, 0.0f, 0.0f, 0.0f);
        fEars.set(model, ears);

        Object body = makePart(model, 16, 16, -4.0f, 0.0f, -2.0f, 8, 12, 4, 0.0f, 0.0f, 0.0f, 0.0f);
        Object bodyWear = makePart(model, 16, 32, -4.0f, 0.0f, -2.0f, 8, 12, 4, 0.25f, 0.0f, 0.0f, 0.0f);
        mAddChild.invoke(body, bodyWear);
        fBody.set(model, body);

        int armW = slim ? 3 : 4;
        float rightOx = slim ? -2.0f : -3.0f;
        float armPy = slim ? 2.5f : 2.0f;

        Object rightArm = makePart(model, 40, 16, rightOx, -2.0f, -2.0f, armW, 12, 4, 0.0f, -5.0f, armPy, 0.0f);
        Object rightArmWear = makePart(model, 40, 32, rightOx, -2.0f, -2.0f, armW, 12, 4, 0.25f, 0.0f, 0.0f, 0.0f);
        mAddChild.invoke(rightArm, rightArmWear);
        fRightArm.set(model, rightArm);

        Object leftArm = makePart(model, 32, 48, -1.0f, -2.0f, -2.0f, armW, 12, 4, 0.0f, 5.0f, armPy, 0.0f);
        Object leftArmWear = makePart(model, 48, 48, -1.0f, -2.0f, -2.0f, armW, 12, 4, 0.25f, 0.0f, 0.0f, 0.0f);
        mAddChild.invoke(leftArm, leftArmWear);
        fLeftArm.set(model, leftArm);

        Object rightLeg = makePart(model, 0, 16, -2.0f, 0.0f, -2.0f, 4, 12, 4, 0.0f, -1.9f, 12.0f, 0.0f);
        Object rightLegWear = makePart(model, 0, 32, -2.0f, 0.0f, -2.0f, 4, 12, 4, 0.25f, 0.0f, 0.0f, 0.0f);
        mAddChild.invoke(rightLeg, rightLegWear);
        fRightLeg.set(model, rightLeg);

        Object leftLeg = makePart(model, 16, 48, -2.0f, 0.0f, -2.0f, 4, 12, 4, 0.0f, 1.9f, 12.0f, 0.0f);
        Object leftLegWear = makePart(model, 0, 48, -2.0f, 0.0f, -2.0f, 4, 12, 4, 0.25f, 0.0f, 0.0f, 0.0f);
        mAddChild.invoke(leftLeg, leftLegWear);
        fLeftLeg.set(model, leftLeg);

        return model;
    }
}