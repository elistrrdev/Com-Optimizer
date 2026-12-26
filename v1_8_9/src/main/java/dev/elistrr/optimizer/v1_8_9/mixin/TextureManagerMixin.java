package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.CustomGuisManager;
import dev.elistrr.optimizer.EmissiveTexturesManager;
import dev.elistrr.optimizer.OptimizerConfig;
import dev.elistrr.optimizer.PackResourceReader;
import dev.elistrr.optimizer.RandomEntitiesManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

@Mixin(targets = "bmj", remap = false)
public abstract class TextureManagerMixin {
    private static final ThreadLocal<Boolean> IN_REDIRECT = new ThreadLocal<Boolean>();
    private static boolean optInit = false;
    private static Method mGetPath;
    private static Method mGetDomain;
    private static Constructor<?> cResLoc;
    private static Method mBind;
    private static Method mGetMc;
    private static Field fScreen;
    private static Field fWorld;
    private static Field fPlayer;
    private static Class<?> clsGuiContainer;
    private static Field fEntX;
    private static Field fEntY;
    private static Field fEntZ;
    private static Constructor<?> cBlockPos;
    private static Method mGetBiome;
    private static Field fBiomeName;

    private static void ensureInit() throws Exception {
        if (optInit) {
            return;
        }
        Class<?> jy = Class.forName("jy");
        Class<?> bmj = Class.forName("bmj");
        Class<?> ave = Class.forName("ave");
        Class<?> pk = Class.forName("pk");
        Class<?> adm = Class.forName("adm");
        Class<?> cj = Class.forName("cj");
        Class<?> ady = Class.forName("ady");
        mGetPath = jy.getMethod("a");
        mGetDomain = jy.getMethod("b");
        cResLoc = jy.getConstructor(String.class);
        mBind = bmj.getMethod("a", jy);
        mGetMc = ave.getMethod("A");
        fScreen = ave.getField("m");
        fWorld = ave.getField("f");
        fPlayer = ave.getField("h");
        clsGuiContainer = Class.forName("ayl");
        fEntX = pk.getField("s");
        fEntY = pk.getField("t");
        fEntZ = pk.getField("u");
        cBlockPos = cj.getConstructor(double.class, double.class, double.class);
        mGetBiome = adm.getMethod("b", cj);
        fBiomeName = ady.getField("ah");
        optInit = true;
    }

    @Inject(method = "a(Ljy;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void optRedirectTexture(@Coerce Object resLoc, CallbackInfo ci) {
        if (Boolean.TRUE.equals(IN_REDIRECT.get()) || resLoc == null) {
            return;
        }
        OptimizerConfig cfg = OptimizerConfig.get();
        if (!cfg.randomEntities && !cfg.customGuis && !cfg.emissiveTextures) {
            return;
        }
        try {
            ensureInit();
            String domain = (String) mGetDomain.invoke(resLoc);
            if (!"minecraft".equals(domain)) {
                return;
            }
            String path = (String) mGetPath.invoke(resLoc);
            if (path == null) {
                return;
            }
            String replacement = null;
            if (cfg.randomEntities) {
                replacement = RandomEntitiesManager.resolveEntityTexture(path);
            }
            if (replacement == null && cfg.customGuis && CustomGuisManager.hasRules() && path.contains("gui/container/")) {
                Object mc = mGetMc.invoke(null);
                if (mc != null && clsGuiContainer.isInstance(fScreen.get(mc))) {
                    Object player = fPlayer.get(mc);
                    Object world = fWorld.get(mc);
                    String biomeName = "";
                    int py = 64;
                    if (player != null && world != null) {
                        double px = fEntX.getDouble(player);
                        double y = fEntY.getDouble(player);
                        double pz = fEntZ.getDouble(player);
                        py = (int) Math.floor(y);
                        Object bp = cBlockPos.newInstance(Double.valueOf(px), Double.valueOf(y), Double.valueOf(pz));
                        Object biome = mGetBiome.invoke(world, bp);
                        if (biome != null) {
                            Object bn = fBiomeName.get(biome);
                            if (bn instanceof String) {
                                biomeName = (String) bn;
                            }
                        }
                    }
                    String guiCandidate = CustomGuisManager.resolveTexture(path, biomeName, py);
                    if (guiCandidate != null && PackResourceReader.exists(guiCandidate)) {
                        replacement = guiCandidate;
                    }
                }
            }
            if (cfg.emissiveTextures) {
                EmissiveTexturesManager.recordBoundTexture(replacement != null ? replacement : path);
            }
            if (replacement != null) {
                IN_REDIRECT.set(Boolean.TRUE);
                try {
                    Object newLoc = cResLoc.newInstance(replacement);
                    mBind.invoke(this, newLoc);
                } finally {
                    IN_REDIRECT.remove();
                }
                ci.cancel();
            }
        } catch (Throwable ignored) {
        }
    }
}