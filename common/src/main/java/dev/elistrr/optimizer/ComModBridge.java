package dev.elistrr.optimizer;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class ComModBridge {
    private static boolean lookupDone = false;
    private static Method mGetProfiles;
    private static Method mGetActiveProfile;
    private static Field fSettings;
    private static Field fLimitUnfocusedFps;
    private static Field fMaxUnfocusedFps;
    private static Field fLimitMenuFps;
    private static Field fMaxMenuFps;
    private static Field fEntityDistance;
    private static Field fTileEntityDistance;
    private static Field fRenderRegions;
    private static Field fLazyChunkLoading;
    private static Field fHudCaching;
    private static Field fUseParticlePhysics;
    private static Field fFixF3Allocation;
    private static Field fBorderlessFullscreen;
    private static long lastRefreshMs = 0L;
    private static Object cachedSettings = null;

    private ComModBridge() {
    }

    private static Object getComSettings() {
        long now = System.currentTimeMillis();
        if (lookupDone && mGetProfiles == null) {
            return null;
        }
        if (now - lastRefreshMs < 200L && cachedSettings != null) {
            return cachedSettings;
        }
        lastRefreshMs = now;
        try {
            if (!lookupDone) {
                lookupDone = true;
                Class<?> rt = Class.forName("dev.elistrr.com.ComRuntime");
                mGetProfiles = rt.getMethod("getProfiles");
                Class<?> pmCls = Class.forName("dev.elistrr.com.config.ProfileManager");
                mGetActiveProfile = pmCls.getMethod("getActiveProfile");
                Class<?> pdCls = Class.forName("dev.elistrr.com.config.ProfileData");
                fSettings = pdCls.getField("settings");
                Class<?> csCls = Class.forName("dev.elistrr.com.config.ComSettings");
                fLimitUnfocusedFps = csCls.getField("limitUnfocusedFps");
                fMaxUnfocusedFps = csCls.getField("maxUnfocusedFps");
                fLimitMenuFps = csCls.getField("limitMenuFps");
                fMaxMenuFps = csCls.getField("maxMenuFps");
                fEntityDistance = csCls.getField("entityDistance");
                fTileEntityDistance = csCls.getField("tileEntityDistance");
                fRenderRegions = csCls.getField("renderRegions");
                fLazyChunkLoading = csCls.getField("lazyChunkLoading");
                fHudCaching = csCls.getField("hudCaching");
                fUseParticlePhysics = csCls.getField("useParticlePhysics");
                fFixF3Allocation = csCls.getField("fixF3AllocationRateTracker");
                fBorderlessFullscreen = csCls.getField("borderlessFullscreen");
                OptimizerDebug.log("ComModBridge linked to Com-Mod settings");
            }
            Object pm = mGetProfiles.invoke(null);
            if (pm == null) {
                return null;
            }
            Object profile = mGetActiveProfile.invoke(pm);
            if (profile == null) {
                return null;
            }
            cachedSettings = fSettings.get(profile);
            return cachedSettings;
        } catch (Throwable ignored) {
            mGetProfiles = null;
            cachedSettings = null;
            return null;
        }
    }

    public static boolean limitUnfocusedFps() {
        Object s = getComSettings();
        if (s != null) {
            try {
                return fLimitUnfocusedFps.getBoolean(s);
            } catch (Throwable ignored) {
            }
        }
        return OptimizerConfig.get().limitUnfocusedFps;
    }

    public static int maxUnfocusedFps() {
        Object s = getComSettings();
        if (s != null) {
            try {
                return Math.max(5, fMaxUnfocusedFps.getInt(s));
            } catch (Throwable ignored) {
            }
        }
        return Math.max(5, OptimizerConfig.get().maxUnfocusedFps);
    }

    public static boolean limitMenuFps() {
        Object s = getComSettings();
        if (s != null) {
            try {
                return fLimitMenuFps.getBoolean(s);
            } catch (Throwable ignored) {
            }
        }
        return OptimizerConfig.get().limitMenuFps;
    }

    public static int maxMenuFps() {
        Object s = getComSettings();
        if (s != null) {
            try {
                return Math.max(10, fMaxMenuFps.getInt(s));
            } catch (Throwable ignored) {
            }
        }
        return Math.max(10, OptimizerConfig.get().maxMenuFps);
    }

    public static int entityDistance() {
        Object s = getComSettings();
        if (s != null) {
            try {
                return Math.max(8, fEntityDistance.getInt(s));
            } catch (Throwable ignored) {
            }
        }
        return Math.max(8, OptimizerConfig.get().entityDistance);
    }

    public static int tileEntityDistance() {
        Object s = getComSettings();
        if (s != null) {
            try {
                return Math.max(8, fTileEntityDistance.getInt(s));
            } catch (Throwable ignored) {
            }
        }
        return Math.max(8, OptimizerConfig.get().tileEntityDistance);
    }

    public static boolean renderRegions() {
        Object s = getComSettings();
        if (s != null) {
            try {
                return fRenderRegions.getBoolean(s);
            } catch (Throwable ignored) {
            }
        }
        return OptimizerConfig.get().renderRegions;
    }

    public static String lazyChunkMode() {
        Object s = getComSettings();
        if (s != null) {
            try {
                Object val = fLazyChunkLoading.get(s);
                if (val instanceof String) {
                    return (String) val;
                }
            } catch (Throwable ignored) {
            }
        }
        return OptimizerConfig.get().lazyChunkLoading ? "Low" : "Off (Vanilla)";
    }

    public static boolean hudCaching() {
        Object s = getComSettings();
        if (s != null) {
            try {
                return fHudCaching.getBoolean(s);
            } catch (Throwable ignored) {
            }
        }
        return false;
    }

    public static boolean useParticlePhysics() {
        Object s = getComSettings();
        if (s != null) {
            try {
                return fUseParticlePhysics.getBoolean(s);
            } catch (Throwable ignored) {
            }
        }
        return false;
    }

    public static boolean fixF3AllocationRateTracker() {
        Object s = getComSettings();
        if (s != null) {
            try {
                return fFixF3Allocation.getBoolean(s);
            } catch (Throwable ignored) {
            }
        }
        return true;
    }

    public static boolean borderlessFullscreen() {
        Object s = getComSettings();
        if (s != null) {
            try {
                return fBorderlessFullscreen.getBoolean(s);
            } catch (Throwable ignored) {
            }
        }
        return OptimizerConfig.get().fullscreenMode == 1;
    }

    public static void setBorderlessFullscreen(boolean borderless) {
        OptimizerConfig.get().fullscreenMode = borderless ? 1 : 0;
        Object s = getComSettings();
        if (s != null) {
            try {
                boolean prev = fBorderlessFullscreen.getBoolean(s);
                if (prev != borderless) {
                    fBorderlessFullscreen.setBoolean(s, borderless);
                    Class<?> rt = Class.forName("dev.elistrr.com.ComRuntime");
                    rt.getMethod("requestFullscreenRefresh").invoke(null);
                    Object pm = mGetProfiles.invoke(null);
                    if (pm != null) {
                        pm.getClass().getMethod("saveDefaultStore").invoke(pm);
                    }
                }
            } catch (Throwable ignored) {
            }
        }
    }

    private static Method mSetSuppressCrosshair = null;
    private static boolean suppressLookupDone = false;

    public static void setSuppressCrosshair(boolean value) {
        if (!suppressLookupDone) {
            suppressLookupDone = true;
            try {
                Class<?> gs = Class.forName("dev.elistrr.com.render.ComGuiState");
                mSetSuppressCrosshair = gs.getMethod("setSuppressCrosshair", boolean.class);
            } catch (Throwable ignored) {
            }
        }
        if (mSetSuppressCrosshair != null) {
            try {
                mSetSuppressCrosshair.invoke(null, Boolean.valueOf(value));
            } catch (Throwable ignored) {
            }
        }
    }
}