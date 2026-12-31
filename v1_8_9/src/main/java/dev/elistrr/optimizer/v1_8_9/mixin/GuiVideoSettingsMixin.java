package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.ComModBridge;
import dev.elistrr.optimizer.OptimizerConfig;
import dev.elistrr.optimizer.OptimizerDebug;
import dev.elistrr.optimizer.VideoPage;
import dev.elistrr.optimizer.v1_8_9.AtlasHook;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.awt.Desktop;
import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

@Mixin(targets = "ayb", remap = false)
public abstract class GuiVideoSettingsMixin {
    private static final int BTN_DONE = 200;
    private static final int BTN_RESET = 201;
    private static final int BTN_ALL_ON = 202;
    private static final int BTN_ALL_OFF = 203;
    private static final int BTN_SHADER_FOLDER = 204;
    private static final int BTN_SHADER_OPTS = 205;

    private static final int PAGE_SHADERS = 300;
    private static final int PAGE_QUALITY = 301;
    private static final int PAGE_DETAILS = 302;
    private static final int PAGE_PERFORMANCE = 303;
    private static final int PAGE_ANIMATIONS = 304;
    private static final int PAGE_OTHER = 305;

    private static boolean reflInit = false;
    private static Field fParent;
    private static Field fGs;
    private static Field fMc;
    private static Field fWidth;
    private static Field fHeight;
    private static Field fButtons;
    private static Field fFont;
    private static Field fGameDir;
    private static Field fDisplayW;
    private static Field fDisplayH;
    private static Method mDisplayGui;
    private static Method mSetResolution;
    private static Method mLoadRenderers;
    private static Method mToggleFullscreen;
    private static Method mGetSoundHandler;
    private static Method mPlayClick;
    private static Method mGetTexMgr;
    private static Method mBindTex;
    private static Method mDrawTextured;
    private static Object fWidgetsTex;
    private static Constructor<?> cScaledRes;
    private static Method mSrW;
    private static Method mSrH;
    private static Field fRenderGlobal;
    private static Method mDrawBg;
    private static Method mDrawRect;
    private static Method mDrawCentered;
    private static Method mDrawString;
    private static Method mSaveOptions;
    private static Constructor<?> cButton;
    private static Field fBtnId;
    private static Field fBtnText;
    private static Field fBtnX;
    private static Field fBtnY;
    private static Field fBtnW;
    private static Field fBtnH;
    private static Field fBtnEnabled;
    private static Field fRd;
    private static Field fMaxFps;
    private static Field fVsync;
    private static Field fAo;
    private static Field fGamma;
    private static Field fGuiScale;
    private static Field fFancy;
    private static Field fBob;
    private static Field fVbo;
    private static Field fAltBlocks;
    private static Field fParticles;
    private static Field fAnaglyph;
    private static Field fFullscreen;
    private static Field fMcFullscreen;
    private static Field fAdvTips;
    private static Field fShadows;
    private static Field fClouds;
    private static Field fMipmap;
    private static Field fHeldTips;
    private static Field fDebugProfiler;

    private VideoPage optPage = VideoPage.MAIN;
    private boolean optKeepPage = false;
    private int optDraggingId = -1;
    private Object optDraggingBtn = null;
    private int optMipmapBefore = 0;
    private int optShaderScroll = 0;
    private List<String> optShaderPacks = new ArrayList<String>();
    private String optGpuInfo = "";

    private static void ensureRefl() throws Exception {
        if (reflInit) {
            return;
        }
        Class<?> ayb = Class.forName("ayb");
        Class<?> axu = Class.forName("axu");
        Class<?> avp = Class.forName("avp");
        Class<?> avs = Class.forName("avs");
        Class<?> ave = Class.forName("ave");
        Class<?> avh = Class.forName("avh");
        Class<?> avn = Class.forName("avn");

        fParent = ayb.getDeclaredField("f");
        fParent.setAccessible(true);
        fGs = ayb.getDeclaredField("g");
        fGs.setAccessible(true);
        fMc = axu.getDeclaredField("j");
        fMc.setAccessible(true);
        fWidth = axu.getField("l");
        fHeight = axu.getField("m");
        fButtons = axu.getDeclaredField("n");
        fButtons.setAccessible(true);
        fFont = axu.getDeclaredField("q");
        fFont.setAccessible(true);
        fGameDir = ave.getField("v");
        fDisplayW = ave.getField("d");
        fDisplayH = ave.getField("e");
        mDisplayGui = ave.getMethod("a", axu);
        mSetResolution = axu.getMethod("a", ave, int.class, int.class);
        fRenderGlobal = ave.getField("g");
        mLoadRenderers = Class.forName("bfr").getMethod("a");
        mToggleFullscreen = ave.getMethod("q");
        mGetSoundHandler = ave.getMethod("W");
        mPlayClick = avs.getMethod("a", Class.forName("bpz"));
        mGetTexMgr = ave.getMethod("P");
        mBindTex = Class.forName("bmj").getMethod("a", Class.forName("jy"));
        mDrawTextured = avp.getMethod("b", int.class, int.class, int.class, int.class, int.class, int.class);
        Field wf = avs.getDeclaredField("a");
        wf.setAccessible(true);
        fWidgetsTex = wf.get(null);
        Class<?> avr = Class.forName("avr");
        cScaledRes = avr.getConstructor(ave);
        mSrW = avr.getMethod("a");
        mSrH = avr.getMethod("b");
        mDrawBg = axu.getMethod("c");
        mDrawRect = avp.getMethod("a", int.class, int.class, int.class, int.class, int.class);
        mDrawCentered = avp.getMethod("a", avn, String.class, int.class, int.class, int.class);
        mDrawString = avn.getMethod("a", String.class, float.class, float.class, int.class);
        mSaveOptions = avh.getMethod("b");
        cButton = avs.getConstructor(int.class, int.class, int.class, int.class, int.class, String.class);
        fBtnId = avs.getField("k");
        fBtnText = avs.getField("j");
        fBtnX = avs.getField("h");
        fBtnY = avs.getField("i");
        fBtnW = avs.getDeclaredField("f");
        fBtnW.setAccessible(true);
        fBtnH = avs.getDeclaredField("g");
        fBtnH.setAccessible(true);
        fBtnEnabled = avs.getField("l");

        fRd = avh.getField("c");
        fMaxFps = avh.getField("g");
        fVsync = avh.getField("t");
        fAo = avh.getField("j");
        fGamma = avh.getField("aJ");
        fGuiScale = avh.getField("aL");
        fFancy = avh.getField("i");
        fBob = avh.getField("d");
        fVbo = avh.getField("u");
        fAltBlocks = avh.getField("v");
        fParticles = avh.getField("aM");
        fAnaglyph = avh.getField("e");
        fFullscreen = avh.getField("s");
        fMcFullscreen = ave.getDeclaredField("T");
        fMcFullscreen.setAccessible(true);
        fAdvTips = avh.getField("y");
        fShadows = avh.getField("W");
        fClouds = avh.getField("h");
        fMipmap = avh.getField("J");
        fHeldTips = avh.getField("D");
        fDebugProfiler = avh.getField("aD");
        reflInit = true;
    }

    private Object getGs() throws Exception {
        return fGs.get(this);
    }

    private Object getMc() throws Exception {
        return fMc.get(this);
    }

    @SuppressWarnings("unchecked")
    private List<Object> getButtons() throws Exception {
        return (List<Object>) fButtons.get(this);
    }

    private void addBtn(int id, int x, int y, int w, int h, String label, boolean enabled) throws Exception {
        Object btn = cButton.newInstance(Integer.valueOf(id), Integer.valueOf(x), Integer.valueOf(y), Integer.valueOf(w), Integer.valueOf(h), label);
        fBtnEnabled.setBoolean(btn, enabled);
        getButtons().add(btn);
    }

    private void addGridBtn(int id, int col, int row, int w, int h, String label) throws Exception {
        int sw = fWidth.getInt(this);
        int sh = fHeight.getInt(this);
        int x = sw / 2 - 155 + col * 160;
        int y = sh / 6 + 21 * row - 12;
        addBtn(id, x, y, w, h, label, true);
    }

    private void addGridBtnDis(int id, int col, int row, int w, int h, String label) throws Exception {
        int sw = fWidth.getInt(this);
        int sh = fHeight.getInt(this);
        int x = sw / 2 - 155 + col * 160;
        int y = sh / 6 + 21 * row - 12;
        addBtn(id, x, y, w, h, label, false);
    }

    private void rebuildButtons() {
        try {
            ensureRefl();
            Object gs = getGs();
            OptimizerConfig cfg = OptimizerConfig.get();
            List<Object> list = getButtons();
            list.clear();
            int sw = fWidth.getInt(this);
            int sh = fHeight.getInt(this);
            int bw = 150;
            int bh = 20;

            if (optPage == VideoPage.MAIN) {
                addGridBtn(1, 0, 0, bw, bh, "Graphics: " + (fFancy.getBoolean(gs) ? "Fancy" : "Fast"));
                addGridBtn(2, 1, 0, bw, bh, renderDistLabel(fRd.getInt(gs)));
                addGridBtn(3, 0, 1, bw, bh, "Smooth Lighting: " + aoLabel(fAo.getInt(gs)));
                addGridBtn(4, 1, 1, bw, bh, maxFpsLabel(fMaxFps.getInt(gs), fVsync.getBoolean(gs)));
                addGridBtn(5, 0, 2, bw, bh, "Smooth Lighting Level: " + (cfg.smoothLightingLevel <= 0.01f ? "OFF" : Math.round(cfg.smoothLightingLevel * 100.0f) + "%"));
                addGridBtn(6, 1, 2, bw, bh, "View Bobbing: " + onOff(fBob.getBoolean(gs)));
                addGridBtn(7, 0, 3, bw, bh, "GUI Scale: " + guiScaleLabel(fGuiScale.getInt(gs)));
                addGridBtn(8, 1, 3, bw, bh, "Use VBOs: " + onOff(fVbo.getBoolean(gs)));
                addGridBtn(9, 0, 4, bw, bh, brightnessLabel(fGamma.getFloat(gs)));
                addGridBtn(10, 1, 4, bw, bh, "Alternate Blocks: " + onOff(fAltBlocks.getBoolean(gs)));
                addGridBtn(11, 0, 5, bw, bh, "Dynamic Lights: " + mode3(cfg.dynamicLights, "OFF", "Fast", "Fancy"));
                addGridBtn(12, 1, 5, bw, bh, "Dynamic FOV: " + onOff(cfg.dynamicFov));
                addGridBtnDis(PAGE_SHADERS, 0, 6, bw, bh, "Shaders...");
                addGridBtn(PAGE_QUALITY, 1, 6, bw, bh, "Quality...");
                addGridBtn(PAGE_DETAILS, 0, 7, bw, bh, "Details...");
                addGridBtn(PAGE_PERFORMANCE, 1, 7, bw, bh, "Performance...");
                addGridBtn(PAGE_ANIMATIONS, 0, 8, bw, bh, "Animations...");
                addGridBtn(PAGE_OTHER, 1, 8, bw, bh, "Other...");
                addBtn(BTN_DONE, sw / 2 - 100, sh / 6 + 168 + 11, 200, 20, "Done", true);
            } else if (optPage == VideoPage.DETAILS) {
                addGridBtn(20, 0, 0, bw, bh, "Clouds: " + mode3(cfg.cloudsMode, "OFF", "Fast", "Fancy"));
                addGridBtn(21, 1, 0, bw, bh, "Cloud Height: " + (cfg.cloudHeight <= 0.01f ? "OFF" : Math.round(cfg.cloudHeight * 100.0f) + "%"));
                addGridBtn(22, 0, 1, bw, bh, "Trees: " + mode3(cfg.treesMode, "Default", "Fast", "Fancy"));
                addGridBtn(23, 1, 1, bw, bh, "Rain & Snow: " + mode3(cfg.rainSnowMode, "Default", "Fast", "OFF"));
                addGridBtn(24, 0, 2, bw, bh, "Sky: " + onOff(cfg.sky));
                addGridBtn(25, 1, 2, bw, bh, "Stars: " + onOff(cfg.stars));
                addGridBtn(26, 0, 3, bw, bh, "Sun & Moon: " + onOff(cfg.sunAndMoon));
                addGridBtn(27, 1, 3, bw, bh, "Show Capes: " + onOff(cfg.showCapes));
                addGridBtn(28, 0, 4, bw, bh, "Fog: " + mode3(cfg.fogMode, "OFF", "Fast", "Fancy"));
                addGridBtn(29, 1, 4, bw, bh, "Fog Start: " + String.format("%.1f", cfg.fogStart));
                addGridBtn(30, 0, 5, bw, bh, "Translucent Blocks: " + mode3(cfg.translucentBlocks, "Default", "Fast", "Fancy"));
                addGridBtn(31, 1, 5, bw, bh, "Held Item Tooltips: " + onOff(fHeldTips.getBoolean(gs)));
                addGridBtn(32, 0, 6, bw, bh, "Dropped Items: " + mode3(cfg.droppedItems, "Default", "Fast", "Fancy"));
                addGridBtn(33, 1, 6, bw, bh, "Entity Shadows: " + onOff(cfg.entityShadows));
                addGridBtn(34, 0, 7, bw, bh, "Vignette: " + mode3(cfg.vignetteMode, "Default", "Fast", "Fancy"));
                addGridBtn(35, 1, 7, bw, bh, "Alternate Blocks: " + onOff(cfg.alternateBlocks));
                addGridBtn(36, 0, 8, bw, bh, "Swamp Colors: " + onOff(cfg.swampColors));
                addGridBtn(37, 1, 8, bw, bh, "Smooth Biomes: " + onOff(cfg.smoothBiomes));
                addBtn(BTN_DONE, sw / 2 - 100, sh / 6 + 168 + 11, 200, 20, "Done", true);
            } else if (optPage == VideoPage.QUALITY) {
                addGridBtn(40, 0, 0, bw, bh, "Mipmap Levels: " + mipmapLabel(fMipmap.getInt(gs)));
                addGridBtn(41, 1, 0, bw, bh, "Mipmap Type: " + mode4(cfg.mipmapType, "Nearest", "Linear", "Bilinear", "Trilinear"));
                addGridBtn(42, 0, 1, bw, bh, "Anisotropic Filtering: " + (cfg.anisotropicFiltering == 0 ? "OFF" : cfg.anisotropicFiltering + "x"));
                addGridBtn(44, 1, 1, bw, bh, "Clear Water: " + onOff(cfg.clearWater));
                addGridBtn(45, 0, 2, bw, bh, "Random Entities: " + onOff(cfg.randomEntities));
                addGridBtn(48, 1, 2, bw, bh, "Custom Fonts: " + onOff(cfg.customFonts));
                addGridBtn(49, 0, 3, bw, bh, "Custom Colors: " + onOff(cfg.customColors));
                addGridBtn(51, 1, 3, bw, bh, "Natural Textures: " + onOff(cfg.naturalTextures));
                addGridBtn(52, 0, 4, bw, bh, "Custom Sky: " + onOff(cfg.customSky));
                addGridBtn(55, 1, 4, bw, bh, "Custom GUIs: " + onOff(cfg.customGuis));
                addGridBtn(56, 0, 5, bw, bh, "Emissive Textures: " + onOff(cfg.emissiveTextures));
                addGridBtn(46, 1, 5, bw, bh, "Better Grass: " + mode3(cfg.betterGrass, "OFF", "Fast", "Fancy"));
                addGridBtn(47, 0, 6, bw, bh, "Better Snow: " + onOff(cfg.betterSnow));
                addGridBtn(50, 1, 6, bw, bh, "Connected Textures: " + mode3(cfg.connectedTextures, "OFF", "Fast", "Fancy"));
                addGridBtn(53, 0, 7, bw, bh, "Custom Items: " + onOff(cfg.customItems));
                addGridBtnDis(54, 1, 7, bw, bh, "Custom Entity Models: " + onOff(cfg.customEntityModels));
                addBtn(BTN_DONE, sw / 2 - 100, sh / 6 + 168 + 11, 200, 20, "Done", true);
            } else if (optPage == VideoPage.PERFORMANCE) {
                addGridBtn(60, 0, 0, bw, bh, "Smooth FPS: " + onOff(cfg.smoothFps));
                addGridBtn(61, 1, 0, bw, bh, "Smooth World: " + onOff(cfg.smoothWorld));
                addGridBtn(62, 0, 1, bw, bh, "Fast Render: " + onOff(cfg.fastRender));
                addGridBtn(63, 1, 1, bw, bh, "Entity Culling: " + onOff(cfg.entityCulling));
                addGridBtn(64, 0, 2, bw, bh, "Chunk Updates: " + cfg.chunkUpdates);
                addGridBtn(65, 1, 2, bw, bh, "Dynamic Updates: " + onOff(cfg.dynamicUpdates));
                addGridBtn(66, 0, 3, bw, bh, "Render Regions: " + onOff(cfg.renderRegions));
                addGridBtn(68, 1, 3, bw, bh, "Smart Animations: " + onOff(cfg.smartAnimations));
                addBtn(BTN_DONE, sw / 2 - 100, sh / 6 + 168, 200, 20, "Done", true);
            } else if (optPage == VideoPage.ANIMATIONS) {
                addGridBtn(70, 0, 0, bw, bh, "Water Animated: " + onOff(cfg.waterAnimated));
                addGridBtn(71, 1, 0, bw, bh, "Lava Animated: " + onOff(cfg.lavaAnimated));
                addGridBtn(72, 0, 1, bw, bh, "Fire Animated: " + onOff(cfg.fireAnimated));
                addGridBtn(73, 1, 1, bw, bh, "Portal Animated: " + onOff(cfg.portalAnimated));
                addGridBtn(74, 0, 2, bw, bh, "Redstone Animated: " + onOff(cfg.redstoneAnimated));
                addGridBtn(75, 1, 2, bw, bh, "Explosion Animated: " + onOff(cfg.explosionAnimated));
                addGridBtn(76, 0, 3, bw, bh, "Flame Animated: " + onOff(cfg.flameAnimated));
                addGridBtn(77, 1, 3, bw, bh, "Smoke Animated: " + onOff(cfg.smokeAnimated));
                addGridBtn(78, 0, 4, bw, bh, "Void Particles: " + onOff(cfg.voidParticles));
                addGridBtn(79, 1, 4, bw, bh, "Water Particles: " + onOff(cfg.waterParticles));
                addGridBtn(80, 0, 5, bw, bh, "Rain Splash: " + onOff(cfg.rainSplash));
                addGridBtn(81, 1, 5, bw, bh, "Portal Particles: " + onOff(cfg.portalParticles));
                addGridBtn(82, 0, 6, bw, bh, "Potion Particles: " + onOff(cfg.potionParticles));
                addGridBtn(83, 1, 6, bw, bh, "Dripping Water/Lava: " + onOff(cfg.drippingWaterLava));
                addGridBtn(84, 0, 7, bw, bh, "Terrain Animated: " + onOff(cfg.terrainAnimated));
                addGridBtn(85, 1, 7, bw, bh, "Textures Animated: " + onOff(cfg.texturesAnimated));
                addGridBtn(86, 0, 8, bw, bh, "Firework Particles: " + onOff(cfg.fireworkParticles));
                addGridBtn(87, 1, 8, bw, bh, "Particles: " + particlesLabel(fParticles.getInt(gs)));
                int by = sh / 6 + 168 + 11;
                addBtn(BTN_ALL_ON, sw / 2 - 155, by, 70, 20, "All ON", true);
                addBtn(BTN_ALL_OFF, sw / 2 - 75, by, 70, 20, "All OFF", true);
                addBtn(BTN_DONE, sw / 2 + 5, by, 150, 20, "Done", true);
            } else if (optPage == VideoPage.OTHER) {
                addGridBtn(90, 0, 0, bw, bh, "Lagometer: " + onOff(cfg.lagometer));
                addGridBtn(91, 1, 0, bw, bh, "Debug Profiler: " + onOff(cfg.debugProfiler));
                addGridBtn(92, 0, 1, bw, bh, "Show FPS: " + onOff(cfg.showFps));
                addGridBtn(93, 1, 1, bw, bh, "Advanced Tooltips: " + onOff(fAdvTips.getBoolean(gs)));
                addGridBtn(94, 0, 2, bw, bh, "Weather: " + onOff(cfg.weather));
                addGridBtn(95, 1, 2, bw, bh, "Time: " + mode3(cfg.timeMode, "Default", "Day Only", "Night Only"));
                addGridBtn(96, 0, 3, bw, bh, "Fullscreen: " + onOff(fMcFullscreen.getBoolean(getMc())));
                addGridBtn(97, 1, 3, bw, bh, "Fullscreen Mode: " + (ComModBridge.borderlessFullscreen() ? "Borderless" : "Default"));
                addGridBtn(98, 0, 4, bw, bh, "3D Anaglyph: " + onOff(fAnaglyph.getBoolean(gs)));
                addGridBtn(99, 1, 4, bw, bh, "Autosave: " + cfg.autosaveMinutes + "min");
                addGridBtn(100, 0, 5, bw, bh, "Screenshot Size: " + (cfg.screenshotSize == 1 ? "Default" : cfg.screenshotSize + "x"));
                addGridBtn(101, 1, 5, bw, bh, "Show GL Errors: " + onOff(cfg.showGlErrors));
                addBtn(BTN_RESET, sw / 2 - 100, sh / 6 + 132, 200, 20, "Reset Video Settings...", true);
                addBtn(BTN_DONE, sw / 2 - 100, sh / 6 + 168, 200, 20, "Done", true);
            } else if (optPage == VideoPage.SHADERS) {
                scanShaderPacks();
                optGpuInfo = "OpenGL: " + GL11.glGetString(GL11.GL_VERSION) + ", " + GL11.glGetString(GL11.GL_VENDOR) + ", " + GL11.glGetString(GL11.GL_RENDERER);
                int rw = 128;
                int rx = sw - rw - 10;
                addBtn(110, rx, 28, rw, 18, "Antialiasing: " + (cfg.shaderAntialiasing == 0 ? "OFF" : cfg.shaderAntialiasing + "x"), true);
                addBtn(111, rx, 48, rw, 18, "Normal Map: " + onOff(cfg.shaderNormalMap), true);
                addBtn(112, rx, 68, rw, 18, "Specular Map: " + onOff(cfg.shaderSpecularMap), true);
                addBtn(113, rx, 88, rw, 18, "Render Quality: " + fmtMult(cfg.shaderRenderQuality), true);
                addBtn(114, rx, 108, rw, 18, "Shadow Quality: " + fmtMult(cfg.shaderShadowQuality), true);
                addBtn(115, rx, 128, rw, 18, "Hand Depth: " + fmtMult(cfg.shaderHandDepth), true);
                addBtn(116, rx, 148, rw, 18, "Old Hand Light: " + mode3(cfg.shaderOldHandLight, "Default", "OFF", "ON"), true);
                addBtn(117, rx, 168, rw, 18, "Old Lighting: " + mode3(cfg.shaderOldLighting, "Default", "OFF", "ON"), true);
                addBtn(BTN_SHADER_FOLDER, sw / 2 - 180, sh - 28, 120, 20, "Shaders Folder", true);
                addBtn(BTN_DONE, sw / 2 - 45, sh - 28, 120, 20, "Done", true);
                addBtn(BTN_SHADER_OPTS, rx, sh - 28, rw, 20, "Shader Options...", false);
            }
        } catch (Throwable ex) {
            OptimizerDebug.log("1.8.9 rebuildButtons error: " + ex);
        }
    }

    private void scanShaderPacks() {
        optShaderPacks.clear();
        optShaderPacks.add("OFF");
        optShaderPacks.add("(internal)");
        try {
            File dir = new File((File) fGameDir.get(getMc()), "shaderpacks");
            if (!dir.exists()) {
                dir.mkdirs();
            }
            File[] files = dir.listFiles();
            if (files != null) {
                for (File f : files) {
                    if (f.isDirectory() || f.getName().toLowerCase().endsWith(".zip")) {
                        optShaderPacks.add(f.getName());
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private void playClick(Object btn) {
        try {
            Object sh = mGetSoundHandler.invoke(getMc());
            if (sh != null && btn != null) {
                mPlayClick.invoke(btn, sh);
            }
        } catch (Throwable ex) {
            OptimizerDebug.log("1.8.9 click sound error: " + ex);
        }
    }

    private void applyMipmapLevels(int before, int value) throws Exception {
        if (before == value) {
            return;
        }
        Object gs = getGs();
        fMipmap.setInt(gs, before);
        Class<?> optCls = Class.forName("avh$a");
        gs.getClass().getMethod("a", optCls, float.class).invoke(gs, optCls.getField("D").get(null), Float.valueOf(value));
    }

    private void reloadWorldRenderers() {
        try {
            Object rg = fRenderGlobal.get(getMc());
            if (rg != null) {
                mLoadRenderers.invoke(rg);
            }
        } catch (Throwable ignored) {
        }
    }

    private void reloadExtraTiles() {
        if (!AtlasHook.needsReload()) {
            return;
        }
        try {
            getMc().getClass().getMethod("e").invoke(getMc());
        } catch (Throwable ex) {
            OptimizerDebug.log("texture reload error: " + ex);
        }
    }

    private void refreshScaledResolution() {
        try {
            Object mc = getMc();
            Object sr = cScaledRes.newInstance(mc);
            int nw = ((Integer) mSrW.invoke(sr)).intValue();
            int nh = ((Integer) mSrH.invoke(sr)).intValue();
            OptimizerDebug.log("1.8.9 GUI scale rescale -> " + nw + "x" + nh + " scale=" + fGuiScale.getInt(getGs()));
            optKeepPage = true;
            mSetResolution.invoke(this, mc, Integer.valueOf(nw), Integer.valueOf(nh));
        } catch (Throwable ex) {
            OptimizerDebug.log("1.8.9 rescale error: " + ex);
        }
    }

    @Inject(method = "b()V", at = @At("HEAD"), cancellable = true, remap = false)
    private void optInitGui(CallbackInfo ci) {
        if (!optKeepPage) {
            optPage = VideoPage.MAIN;
        }
        optKeepPage = false;
        optDraggingId = -1;
        optDraggingBtn = null;
        rebuildButtons();
        ci.cancel();
    }

    @Inject(method = "k()V", at = @At("HEAD"), cancellable = true, remap = false)
    private void optMouseInput(CallbackInfo ci) {
        try {
            ensureRefl();
            Object mc = getMc();
            int sw = fWidth.getInt(this);
            int sh = fHeight.getInt(this);
            int dw = Math.max(1, fDisplayW.getInt(mc));
            int dh = Math.max(1, fDisplayH.getInt(mc));
            int mx = Mouse.getEventX() * sw / dw;
            int my = sh - Mouse.getEventY() * sh / dh - 1;
            int btn = Mouse.getEventButton();
            if (Mouse.getEventButtonState()) {
                handleClick(mx, my, btn);
            } else if (btn != -1) {
                handleRelease();
            }
            if (optPage == VideoPage.SHADERS) {
                int wheel = Mouse.getEventDWheel();
                if (wheel != 0) {
                    optShaderScroll -= (wheel > 0 ? 1 : -1);
                    if (optShaderScroll < 0) {
                        optShaderScroll = 0;
                    }
                    int max = Math.max(0, optShaderPacks.size() - 8);
                    if (optShaderScroll > max) {
                        optShaderScroll = max;
                    }
                }
            }
        } catch (Throwable ex) {
            OptimizerDebug.log("1.8.9 mouseInput error: " + ex);
        }
        ci.cancel();
    }

    @Inject(method = "a(Lavs;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void optAction(@Coerce Object button, CallbackInfo ci) {
        handleAction(button);
        ci.cancel();
    }

    private void handleAction(Object button) {
        try {
            ensureRefl();
            playClick(button);
            int id = fBtnId.getInt(button);
            Object gs = getGs();
            OptimizerConfig cfg = OptimizerConfig.get();
            OptimizerDebug.log("1.8.9 video click page=" + optPage + " id=" + id);

            if (id == BTN_DONE) {
                mSaveOptions.invoke(gs);
                cfg.save();
                if (optPage == VideoPage.MAIN) {
                    optKeepPage = false;
                    mDisplayGui.invoke(getMc(), fParent.get(this));
                } else {
                    optPage = VideoPage.MAIN;
                    rebuildButtons();
                }
                return;
            }
            if (id == PAGE_SHADERS) {
                optPage = VideoPage.SHADERS;
                rebuildButtons();
                return;
            }
            if (id == PAGE_QUALITY) {
                optPage = VideoPage.QUALITY;
                rebuildButtons();
                return;
            }
            if (id == PAGE_DETAILS) {
                optPage = VideoPage.DETAILS;
                rebuildButtons();
                return;
            }
            if (id == PAGE_PERFORMANCE) {
                optPage = VideoPage.PERFORMANCE;
                rebuildButtons();
                return;
            }
            if (id == PAGE_ANIMATIONS) {
                optPage = VideoPage.ANIMATIONS;
                rebuildButtons();
                return;
            }
            if (id == PAGE_OTHER) {
                optPage = VideoPage.OTHER;
                rebuildButtons();
                return;
            }
            if (id == BTN_ALL_ON) {
                cfg.setAllAnimations(true);
                fParticles.setInt(gs, 0);
                rebuildButtons();
                return;
            }
            if (id == BTN_ALL_OFF) {
                cfg.setAllAnimations(false);
                fParticles.setInt(gs, 2);
                rebuildButtons();
                return;
            }
            if (id == BTN_RESET) {
                cfg.resetVideoSettings();
                fRd.setInt(gs, 12);
                fMaxFps.setInt(gs, 120);
                fAo.setInt(gs, 2);
                fGamma.setFloat(gs, 1.0f);
                fFancy.setBoolean(gs, true);
                fBob.setBoolean(gs, true);
                fParticles.setInt(gs, 0);
                fClouds.setInt(gs, cfg.cloudsMode);
                fShadows.setBoolean(gs, cfg.entityShadows);
                fAltBlocks.setBoolean(gs, cfg.alternateBlocks);
                reloadWorldRenderers();
                mSaveOptions.invoke(gs);
                reloadExtraTiles();
                rebuildButtons();
                return;
            }
            if (id == BTN_SHADER_FOLDER) {
                try {
                    File dir = new File((File) fGameDir.get(getMc()), "shaderpacks");
                    if (!dir.exists()) {
                        dir.mkdirs();
                    }
                    Desktop.getDesktop().open(dir);
                } catch (Throwable ignored) {
                }
                return;
            }

            switch (id) {
                case 1:
                    fFancy.setBoolean(gs, !fFancy.getBoolean(gs));
                    reloadWorldRenderers();
                    break;
                case 3:
                    fAo.setInt(gs, (fAo.getInt(gs) + 1) % 3);
                    reloadWorldRenderers();
                    break;
                case 6: fBob.setBoolean(gs, !fBob.getBoolean(gs)); break;
                case 7:
                    fGuiScale.setInt(gs, (fGuiScale.getInt(gs) + 1) % 4);
                    mSaveOptions.invoke(gs);
                    refreshScaledResolution();
                    return;
                case 8:
                    fVbo.setBoolean(gs, !fVbo.getBoolean(gs));
                    reloadWorldRenderers();
                    break;
                case 10:
                    fAltBlocks.setBoolean(gs, !fAltBlocks.getBoolean(gs));
                    cfg.alternateBlocks = fAltBlocks.getBoolean(gs);
                    reloadWorldRenderers();
                    break;
                case 11: cfg.dynamicLights = (cfg.dynamicLights + 1) % 3; break;
                case 12: cfg.dynamicFov = !cfg.dynamicFov; break;

                case 20:
                    cfg.cloudsMode = (cfg.cloudsMode + 1) % 3;
                    fClouds.setInt(gs, cfg.cloudsMode);
                    break;
                case 22:
                    cfg.treesMode = (cfg.treesMode + 1) % 3;
                    reloadWorldRenderers();
                    break;
                case 23: cfg.rainSnowMode = (cfg.rainSnowMode + 1) % 3; break;
                case 24: cfg.sky = !cfg.sky; break;
                case 25: cfg.stars = !cfg.stars; break;
                case 26: cfg.sunAndMoon = !cfg.sunAndMoon; break;
                case 27: cfg.showCapes = !cfg.showCapes; break;
                case 28: cfg.fogMode = (cfg.fogMode + 1) % 3; break;
                case 29: cfg.fogStart = cfg.fogStart >= 0.8f ? 0.2f : Math.round((cfg.fogStart + 0.2f) * 10.0f) / 10.0f; break;
                case 30:
                    cfg.translucentBlocks = (cfg.translucentBlocks + 1) % 3;
                    reloadWorldRenderers();
                    break;
                case 31: fHeldTips.setBoolean(gs, !fHeldTips.getBoolean(gs)); break;
                case 32: cfg.droppedItems = (cfg.droppedItems + 1) % 3; break;
                case 33:
                    cfg.entityShadows = !cfg.entityShadows;
                    fShadows.setBoolean(gs, cfg.entityShadows);
                    break;
                case 34: cfg.vignetteMode = (cfg.vignetteMode + 1) % 3; break;
                case 35:
                    cfg.alternateBlocks = !cfg.alternateBlocks;
                    fAltBlocks.setBoolean(gs, cfg.alternateBlocks);
                    reloadWorldRenderers();
                    break;
                case 36:
                    cfg.swampColors = !cfg.swampColors;
                    reloadWorldRenderers();
                    break;
                case 37:
                    cfg.smoothBiomes = !cfg.smoothBiomes;
                    reloadWorldRenderers();
                    break;

                case 41: cfg.mipmapType = (cfg.mipmapType + 1) % 4; break;
                case 44: cfg.clearWater = !cfg.clearWater; break;
                case 45: cfg.randomEntities = !cfg.randomEntities; break;
                case 46:
                    cfg.betterGrass = (cfg.betterGrass + 1) % 3;
                    reloadWorldRenderers();
                    break;
                case 47:
                    cfg.betterSnow = !cfg.betterSnow;
                    reloadWorldRenderers();
                    break;
                case 48: cfg.customFonts = !cfg.customFonts; break;
                case 49:
                    cfg.customColors = !cfg.customColors;
                    reloadWorldRenderers();
                    break;
                case 50:
                    cfg.connectedTextures = (cfg.connectedTextures + 1) % 3;
                    reloadExtraTiles();
                    reloadWorldRenderers();
                    break;
                case 51:
                    cfg.naturalTextures = !cfg.naturalTextures;
                    reloadWorldRenderers();
                    break;
                case 52: cfg.customSky = !cfg.customSky; break;
                case 53:
                    cfg.customItems = !cfg.customItems;
                    reloadExtraTiles();
                    break;
                case 54: cfg.customEntityModels = !cfg.customEntityModels; break;
                case 55: cfg.customGuis = !cfg.customGuis; break;
                case 56: cfg.emissiveTextures = !cfg.emissiveTextures; break;

                case 60: cfg.smoothFps = !cfg.smoothFps; break;
                case 61: cfg.smoothWorld = !cfg.smoothWorld; break;
                case 62: cfg.fastRender = !cfg.fastRender; break;
                case 63: cfg.entityCulling = !cfg.entityCulling; break;
                case 64: cfg.chunkUpdates = cfg.chunkUpdates >= 5 ? 1 : cfg.chunkUpdates + 1; break;
                case 65: cfg.dynamicUpdates = !cfg.dynamicUpdates; break;
                case 66: cfg.renderRegions = !cfg.renderRegions; break;
                case 68: cfg.smartAnimations = !cfg.smartAnimations; break;

                case 70: cfg.waterAnimated = !cfg.waterAnimated; break;
                case 71: cfg.lavaAnimated = !cfg.lavaAnimated; break;
                case 72: cfg.fireAnimated = !cfg.fireAnimated; break;
                case 73: cfg.portalAnimated = !cfg.portalAnimated; break;
                case 74: cfg.redstoneAnimated = !cfg.redstoneAnimated; break;
                case 75: cfg.explosionAnimated = !cfg.explosionAnimated; break;
                case 76: cfg.flameAnimated = !cfg.flameAnimated; break;
                case 77: cfg.smokeAnimated = !cfg.smokeAnimated; break;
                case 78: cfg.voidParticles = !cfg.voidParticles; break;
                case 79: cfg.waterParticles = !cfg.waterParticles; break;
                case 80: cfg.rainSplash = !cfg.rainSplash; break;
                case 81: cfg.portalParticles = !cfg.portalParticles; break;
                case 82: cfg.potionParticles = !cfg.potionParticles; break;
                case 83: cfg.drippingWaterLava = !cfg.drippingWaterLava; break;
                case 84: cfg.terrainAnimated = !cfg.terrainAnimated; break;
                case 85: cfg.texturesAnimated = !cfg.texturesAnimated; break;
                case 86: cfg.fireworkParticles = !cfg.fireworkParticles; break;
                case 87: fParticles.setInt(gs, (fParticles.getInt(gs) + 1) % 3); break;

                case 90: cfg.lagometer = !cfg.lagometer; break;
                case 91:
                    cfg.debugProfiler = !cfg.debugProfiler;
                    fDebugProfiler.setBoolean(gs, cfg.debugProfiler);
                    break;
                case 92: cfg.showFps = !cfg.showFps; break;
                case 93: fAdvTips.setBoolean(gs, !fAdvTips.getBoolean(gs)); break;
                case 94: cfg.weather = !cfg.weather; break;
                case 95: cfg.timeMode = (cfg.timeMode + 1) % 3; break;
                case 96:
                    optKeepPage = true;
                    mToggleFullscreen.invoke(getMc());
                    fFullscreen.setBoolean(gs, fMcFullscreen.getBoolean(getMc()));
                    break;
                case 97:
                    optKeepPage = true;
                    ComModBridge.setBorderlessFullscreen(!ComModBridge.borderlessFullscreen());
                    break;
                case 98: fAnaglyph.setBoolean(gs, !fAnaglyph.getBoolean(gs)); break;
                case 99: cfg.autosaveMinutes = cfg.autosaveMinutes >= 30 ? 3 : (cfg.autosaveMinutes == 3 ? 6 : (cfg.autosaveMinutes == 6 ? 15 : 30)); break;
                case 100: cfg.screenshotSize = cfg.screenshotSize >= 4 ? 1 : cfg.screenshotSize + 1; break;
                case 101: cfg.showGlErrors = !cfg.showGlErrors; break;

                case 110: cfg.shaderAntialiasing = cfg.shaderAntialiasing >= 8 ? 0 : (cfg.shaderAntialiasing == 0 ? 2 : cfg.shaderAntialiasing * 2); break;
                case 111: cfg.shaderNormalMap = !cfg.shaderNormalMap; break;
                case 112: cfg.shaderSpecularMap = !cfg.shaderSpecularMap; break;
                case 113: cfg.shaderRenderQuality = cycleMult(cfg.shaderRenderQuality); break;
                case 114: cfg.shaderShadowQuality = cycleMult(cfg.shaderShadowQuality); break;
                case 115: cfg.shaderHandDepth = cycleMult(cfg.shaderHandDepth); break;
                case 116: cfg.shaderOldHandLight = (cfg.shaderOldHandLight + 1) % 3; break;
                case 117: cfg.shaderOldLighting = (cfg.shaderOldLighting + 1) % 3; break;
                default: break;
            }
            cfg.save();
            mSaveOptions.invoke(gs);
            rebuildButtons();
        } catch (Throwable ex) {
            OptimizerDebug.log("1.8.9 action error: " + ex);
        }
    }

    private void handleClick(int mx, int my, int button) {
        if (button != 0) {
            return;
        }
        try {
            ensureRefl();
            if (optPage == VideoPage.SHADERS) {
                int sw = fWidth.getInt(this);
                int sh = fHeight.getInt(this);
                int lx = 10;
                int lw = sw - 158;
                int ly = 28;
                int lh = sh - 70;
                if (mx >= lx && mx <= lx + lw && my >= ly && my <= ly + lh) {
                    int idx = optShaderScroll + (my - ly - 4) / 14;
                    if (idx >= 0 && idx < optShaderPacks.size()) {
                        OptimizerConfig.get().selectedShader = optShaderPacks.get(idx);
                        OptimizerConfig.get().save();
                    }
                    return;
                }
            }
            List<Object> snapshot = new ArrayList<Object>(getButtons());
            for (Object btn : snapshot) {
                if (!fBtnEnabled.getBoolean(btn)) {
                    continue;
                }
                int id = fBtnId.getInt(btn);
                int bx = fBtnX.getInt(btn);
                int by = fBtnY.getInt(btn);
                int bw = fBtnW.getInt(btn);
                int bh = fBtnH.getInt(btn);
                if (mx >= bx && mx <= bx + bw && my >= by && my <= by + bh) {
                    if (isSliderId(id)) {
                        optDraggingId = id;
                        optDraggingBtn = btn;
                        optMipmapBefore = fMipmap.getInt(getGs());
                        updateSlider(id, bx, bw, mx);
                    } else {
                        handleAction(btn);
                    }
                    return;
                }
            }
        } catch (Throwable ex) {
            OptimizerDebug.log("1.8.9 click error: " + ex);
        }
    }

    private void handleRelease() {
        if (optDraggingId != -1) {
            int released = optDraggingId;
            Object btn = optDraggingBtn;
            optDraggingId = -1;
            optDraggingBtn = null;
            playClick(btn);
            try {
                if (released == 5) {
                    reloadWorldRenderers();
                } else if (released == 40) {
                    applyMipmapLevels(optMipmapBefore, fMipmap.getInt(getGs()));
                }
                mSaveOptions.invoke(getGs());
                OptimizerConfig.get().save();
            } catch (Throwable ignored) {
            }
        }
    }

    @Inject(method = "a(III)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void optMouseClicked(int mx, int my, int button, CallbackInfo ci) {
        handleClick(mx, my, button);
        ci.cancel();
    }

    @Inject(method = "b(III)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void optMouseReleased(int mx, int my, int state, CallbackInfo ci) {
        handleRelease();
        ci.cancel();
    }

    @Inject(method = "a(IIF)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void optDrawScreen(int mx, int my, float partialTicks, CallbackInfo ci) {
        try {
            ensureRefl();
            mDrawBg.invoke(this);
            int sw = fWidth.getInt(this);
            int sh = fHeight.getInt(this);
            Object fr = fFont.get(this);
            mDrawCentered.invoke(this, fr, optPage.title, Integer.valueOf(sw / 2), Integer.valueOf(12), Integer.valueOf(0xFFFFFF));

            if (optDraggingId != -1) {
                for (Object btn : getButtons()) {
                    if (fBtnId.getInt(btn) == optDraggingId) {
                        updateSlider(optDraggingId, fBtnX.getInt(btn), fBtnW.getInt(btn), mx);
                        break;
                    }
                }
            }

            if (optPage == VideoPage.SHADERS) {
                int lx = 10;
                int lw = sw - 158;
                int ly = 28;
                int lh = sh - 70;
                mDrawRect.invoke(null, Integer.valueOf(lx), Integer.valueOf(ly), Integer.valueOf(lx + lw), Integer.valueOf(ly + lh), Integer.valueOf(0xAA000000));
                int maxRows = Math.max(1, (lh - 8) / 14);
                String selected = OptimizerConfig.get().selectedShader;
                for (int i = 0; i < maxRows; i++) {
                    int idx = optShaderScroll + i;
                    if (idx >= optShaderPacks.size()) {
                        break;
                    }
                    String name = optShaderPacks.get(idx);
                    int ry = ly + 4 + i * 14;
                    if (name.equalsIgnoreCase(selected)) {
                        mDrawRect.invoke(null, Integer.valueOf(lx + 2), Integer.valueOf(ry - 1), Integer.valueOf(lx + lw - 2), Integer.valueOf(ry + 12), Integer.valueOf(0xFF000000));
                        mDrawRect.invoke(null, Integer.valueOf(lx + 2), Integer.valueOf(ry - 1), Integer.valueOf(lx + lw - 2), Integer.valueOf(ry), Integer.valueOf(0xFF808080));
                        mDrawRect.invoke(null, Integer.valueOf(lx + 2), Integer.valueOf(ry + 11), Integer.valueOf(lx + lw - 2), Integer.valueOf(ry + 12), Integer.valueOf(0xFF808080));
                    }
                    mDrawCentered.invoke(this, fr, name, Integer.valueOf(lx + lw / 2), Integer.valueOf(ry + 2), Integer.valueOf(0xFFFFFF));
                }
                mDrawCentered.invoke(this, fr, optGpuInfo, Integer.valueOf(sw / 2), Integer.valueOf(sh - 40), Integer.valueOf(0xA0A0A0));
            }

            Object mc = getMc();
            Method mDrawBtn = Class.forName("avs").getMethod("a", Class.forName("ave"), int.class, int.class);
            for (Object btn : getButtons()) {
                int id = fBtnId.getInt(btn);
                if (isSliderId(id)) {
                    drawSliderButton(btn, fr, mc, mx, my);
                } else {
                    mDrawBtn.invoke(btn, mc, Integer.valueOf(mx), Integer.valueOf(my));
                }
            }
            ci.cancel();
        } catch (Throwable ex) {
            OptimizerDebug.log("1.8.9 drawScreen error: " + ex);
        }
    }

    private void drawSliderButton(Object btn, Object fr, Object mc, int mx, int my) throws Exception {
        int bx = fBtnX.getInt(btn);
        int by = fBtnY.getInt(btn);
        int bw = fBtnW.getInt(btn);
        int bh = fBtnH.getInt(btn);
        int id = fBtnId.getInt(btn);
        float norm = getSliderNorm(id);
        boolean hover = mx >= bx && mx <= bx + bw && my >= by && my <= by + bh;
        boolean active = hover || id == optDraggingId;
        Object tm = mGetTexMgr.invoke(mc);
        mBindTex.invoke(tm, fWidgetsTex);
        GL11.glColor4f(1.0f, 1.0f, 1.0f, 1.0f);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        int halfW = bw / 2;
        mDrawTextured.invoke(btn, Integer.valueOf(bx), Integer.valueOf(by), Integer.valueOf(0), Integer.valueOf(46), Integer.valueOf(halfW), Integer.valueOf(bh));
        mDrawTextured.invoke(btn, Integer.valueOf(bx + halfW), Integer.valueOf(by), Integer.valueOf(200 - halfW), Integer.valueOf(46), Integer.valueOf(halfW), Integer.valueOf(bh));
        int kx = bx + (int) (norm * (float) (bw - 8));
        mDrawTextured.invoke(btn, Integer.valueOf(kx), Integer.valueOf(by), Integer.valueOf(0), Integer.valueOf(66), Integer.valueOf(4), Integer.valueOf(bh));
        mDrawTextured.invoke(btn, Integer.valueOf(kx + 4), Integer.valueOf(by), Integer.valueOf(196), Integer.valueOf(66), Integer.valueOf(4), Integer.valueOf(bh));
        String txt = (String) fBtnText.get(btn);
        mDrawCentered.invoke(this, fr, txt, Integer.valueOf(bx + bw / 2), Integer.valueOf(by + (bh - 8) / 2), Integer.valueOf(active ? 0xFFFFA0 : 0xE0E0E0));
    }

    private float getSliderNorm(int id) throws Exception {
        Object gs = getGs();
        OptimizerConfig cfg = OptimizerConfig.get();
        if (id == 2) return clamp((fRd.getInt(gs) - 2) / 30.0f);
        if (id == 4) return fVsync.getBoolean(gs) ? 0.0f : clamp(fMaxFps.getInt(gs) / 260.0f);
        if (id == 5) return clamp(cfg.smoothLightingLevel);
        if (id == 9) return clamp(fGamma.getFloat(gs));
        if (id == 21) return clamp(cfg.cloudHeight);
        if (id == 40) return clamp(fMipmap.getInt(gs) / 4.0f);
        if (id == 42) return clamp(cfg.anisotropicFiltering / 16.0f);
        return 0.0f;
    }

    private void updateSlider(int id, int bx, int bw, int mx) throws Exception {
        float norm = clamp((float) (mx - (bx + 4)) / (float) Math.max(1, bw - 8));
        Object gs = getGs();
        OptimizerConfig cfg = OptimizerConfig.get();
        if (id == 2) {
            fRd.setInt(gs, 2 + Math.round(norm * 30.0f));
        } else if (id == 4) {
            int step = Math.round(norm * 26.0f) * 10;
            if (step <= 0) {
                fVsync.setBoolean(gs, true);
                fMaxFps.setInt(gs, 260);
                Display.setVSyncEnabled(true);
            } else {
                fVsync.setBoolean(gs, false);
                fMaxFps.setInt(gs, step);
                Display.setVSyncEnabled(false);
            }
        } else if (id == 5) {
            cfg.smoothLightingLevel = norm;
        } else if (id == 9) {
            fGamma.setFloat(gs, norm);
        } else if (id == 21) {
            cfg.cloudHeight = norm;
        } else if (id == 40) {
            fMipmap.setInt(gs, Math.round(norm * 4.0f));
        } else if (id == 42) {
            int[] steps = new int[]{0, 2, 4, 8, 16};
            cfg.anisotropicFiltering = steps[Math.round(norm * 4.0f)];
        }
        rebuildButtons();
    }

    private static boolean isSliderId(int id) {
        return id == 2 || id == 4 || id == 5 || id == 9 || id == 21 || id == 40 || id == 42;
    }

    private static float clamp(float v) {
        return Math.max(0.0f, Math.min(1.0f, v));
    }

    private static String onOff(boolean v) {
        return v ? "ON" : "OFF";
    }

    private static String mode3(int v, String a, String b, String c) {
        if (v == 1) return b;
        if (v == 2) return c;
        return a;
    }

    private static String mode4(int v, String a, String b, String c, String d) {
        if (v == 1) return b;
        if (v == 2) return c;
        if (v == 3) return d;
        return a;
    }

    private static String renderDistLabel(int rd) {
        String tag = rd <= 4 ? "Tiny" : (rd <= 8 ? "Short" : (rd <= 12 ? "Normal" : (rd <= 16 ? "Far" : "Extreme")));
        return "Render Distance: " + rd + " " + tag;
    }

    private static String aoLabel(int ao) {
        if (ao == 1) return "Minimum";
        if (ao == 2) return "Maximum";
        return "OFF";
    }

    private static String maxFpsLabel(int fps, boolean vsync) {
        if (vsync) return "Max Framerate: VSync";
        return fps >= 260 ? "Max Framerate: Unlimited" : "Max Framerate: " + fps + " fps";
    }

    private static String guiScaleLabel(int s) {
        if (s == 1) return "Small";
        if (s == 2) return "Normal";
        if (s == 3) return "Large";
        return "Auto";
    }

    private static String brightnessLabel(float g) {
        if (g <= 0.01f) return "Brightness: Moody";
        if (g >= 0.99f) return "Brightness: Bright";
        return "Brightness: +" + Math.round(g * 100.0f) + "%";
    }

    private static String mipmapLabel(int m) {
        if (m <= 0) return "OFF";
        if (m >= 4) return "Maximum";
        return String.valueOf(m);
    }

    private static String particlesLabel(int p) {
        if (p == 1) return "Decreased";
        if (p == 2) return "Minimal";
        return "All";
    }

    private static String fmtMult(float v) {
        return v == (int) v ? ((int) v + "x") : String.format("%.1fx", v);
    }

    private static float cycleMult(float v) {
        if (v < 0.75f) return 1.0f;
        if (v < 1.25f) return 1.5f;
        if (v < 1.75f) return 2.0f;
        return 0.5f;
    }
}