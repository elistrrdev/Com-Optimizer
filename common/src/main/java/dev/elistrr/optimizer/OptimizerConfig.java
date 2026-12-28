package dev.elistrr.optimizer;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

public final class OptimizerConfig {
    private static final String FILE_NAME = "com-optimizer.properties";
    private static OptimizerConfig instance;

    public float smoothLightingLevel = 0.0f;
    public int dynamicLights = 0;
    public boolean dynamicFov = false;

    public int cloudsMode = 0;
    public float cloudHeight = 0.0f;
    public int treesMode = 1;
    public int rainSnowMode = 0;
    public boolean sky = true;
    public boolean stars = false;
    public boolean sunAndMoon = false;
    public boolean showCapes = true;
    public int fogMode = 0;
    public float fogStart = 0.2f;
    public int translucentBlocks = 0;
    public int droppedItems = 0;
    public boolean entityShadows = false;
    public int vignetteMode = 1;
    public boolean alternateBlocks = true;
    public boolean swampColors = false;
    public boolean smoothBiomes = true;

    public int mipmapType = 0;
    public int anisotropicFiltering = 0;
    public boolean clearWater = false;
    public boolean randomEntities = true;
    public int betterGrass = 0;
    public boolean betterSnow = false;
    public boolean customFonts = true;
    public boolean customColors = true;
    public int connectedTextures = 0;
    public boolean naturalTextures = false;
    public boolean customSky = true;
    public boolean customItems = true;
    public boolean customEntityModels = true;
    public boolean customGuis = true;
    public boolean emissiveTextures = true;

    public boolean smoothFps = true;
    public boolean smoothWorld = true;
    public boolean fastRender = false;
    public boolean fastMath = true;
    public int chunkUpdates = 1;
    public boolean dynamicUpdates = true;
    public boolean renderRegions = true;
    public boolean lazyChunkLoading = false;
    public boolean smartAnimations = false;

    public boolean waterAnimated = true;
    public boolean lavaAnimated = true;
    public boolean fireAnimated = true;
    public boolean portalAnimated = true;
    public boolean redstoneAnimated = true;
    public boolean explosionAnimated = true;
    public boolean flameAnimated = true;
    public boolean smokeAnimated = true;
    public boolean voidParticles = true;
    public boolean waterParticles = true;
    public boolean rainSplash = true;
    public boolean portalParticles = true;
    public boolean potionParticles = true;
    public boolean drippingWaterLava = true;
    public boolean terrainAnimated = true;
    public boolean texturesAnimated = true;
    public boolean fireworkParticles = true;

    public boolean lagometer = false;
    public boolean debugProfiler = false;
    public boolean showFps = false;
    public boolean weather = true;
    public int timeMode = 0;
    public int fullscreenMode = 0;
    public int autosaveMinutes = 6;
    public int screenshotSize = 1;
    public boolean showGlErrors = true;

    public String selectedShader = "OFF";
    public int shaderAntialiasing = 0;
    public boolean shaderNormalMap = true;
    public boolean shaderSpecularMap = true;
    public float shaderRenderQuality = 1.0f;
    public float shaderShadowQuality = 1.0f;
    public float shaderHandDepth = 1.0f;
    public int shaderOldHandLight = 0;
    public int shaderOldLighting = 0;

    public boolean limitUnfocusedFps = true;
    public int maxUnfocusedFps = 25;
    public boolean limitMenuFps = true;
    public int maxMenuFps = 120;
    public int entityDistance = 48;
    public int tileEntityDistance = 48;

    private File configFile;

    private OptimizerConfig() {
    }

    public static synchronized OptimizerConfig get() {
        if (instance == null) {
            instance = new OptimizerConfig();
        }
        return instance;
    }

    public void initOnce(File gameDir) {
        if (configFile == null) {
            init(gameDir);
        }
    }

    public void init(File gameDir) {
        if (gameDir == null) {
            OptimizerDebug.log("config init skipped: null gameDir");
            return;
        }
        this.configFile = new File(gameDir, FILE_NAME);
        OptimizerDebug.log("config init path=" + this.configFile.getAbsolutePath() + " exists=" + this.configFile.isFile());
        load();
    }

    public void load() {
        if (configFile == null || !configFile.isFile()) {
            return;
        }
        Properties p = new Properties();
        FileInputStream in = null;
        try {
            in = new FileInputStream(configFile);
            p.load(in);
            smoothLightingLevel = getFloat(p, "smoothLightingLevel", smoothLightingLevel);
            dynamicLights = getInt(p, "dynamicLights", dynamicLights);
            dynamicFov = getBool(p, "dynamicFov", dynamicFov);

            cloudsMode = getInt(p, "cloudsMode", cloudsMode);
            cloudHeight = getFloat(p, "cloudHeight", cloudHeight);
            treesMode = getInt(p, "treesMode", treesMode);
            rainSnowMode = getInt(p, "rainSnowMode", rainSnowMode);
            sky = getBool(p, "sky", sky);
            stars = getBool(p, "stars", stars);
            sunAndMoon = getBool(p, "sunAndMoon", sunAndMoon);
            showCapes = getBool(p, "showCapes", showCapes);
            fogMode = getInt(p, "fogMode", fogMode);
            fogStart = getFloat(p, "fogStart", fogStart);
            translucentBlocks = getInt(p, "translucentBlocks", translucentBlocks);
            droppedItems = getInt(p, "droppedItems", droppedItems);
            entityShadows = getBool(p, "entityShadows", entityShadows);
            vignetteMode = getInt(p, "vignetteMode", vignetteMode);
            alternateBlocks = getBool(p, "alternateBlocks", alternateBlocks);
            swampColors = getBool(p, "swampColors", swampColors);
            smoothBiomes = getBool(p, "smoothBiomes", smoothBiomes);

            mipmapType = getInt(p, "mipmapType", mipmapType);
            anisotropicFiltering = getInt(p, "anisotropicFiltering", anisotropicFiltering);
            clearWater = getBool(p, "clearWater", clearWater);
            randomEntities = getBool(p, "randomEntities", randomEntities);
            betterGrass = getInt(p, "betterGrass", betterGrass);
            betterSnow = getBool(p, "betterSnow", betterSnow);
            customFonts = getBool(p, "customFonts", customFonts);
            customColors = getBool(p, "customColors", customColors);
            connectedTextures = getInt(p, "connectedTextures", connectedTextures);
            naturalTextures = getBool(p, "naturalTextures", naturalTextures);
            customSky = getBool(p, "customSky", customSky);
            customItems = getBool(p, "customItems", customItems);
            customEntityModels = getBool(p, "customEntityModels", customEntityModels);
            customGuis = getBool(p, "customGuis", customGuis);
            emissiveTextures = getBool(p, "emissiveTextures", emissiveTextures);

            smoothFps = getBool(p, "smoothFps", smoothFps);
            smoothWorld = getBool(p, "smoothWorld", smoothWorld);
            fastRender = getBool(p, "fastRender", fastRender);
            fastMath = getBool(p, "fastMath", fastMath);
            chunkUpdates = Math.max(1, Math.min(5, getInt(p, "chunkUpdates", chunkUpdates)));
            dynamicUpdates = getBool(p, "dynamicUpdates", dynamicUpdates);
            renderRegions = getBool(p, "renderRegions", renderRegions);
            lazyChunkLoading = getBool(p, "lazyChunkLoading", lazyChunkLoading);
            smartAnimations = getBool(p, "smartAnimations", smartAnimations);

            waterAnimated = getBool(p, "waterAnimated", waterAnimated);
            lavaAnimated = getBool(p, "lavaAnimated", lavaAnimated);
            fireAnimated = getBool(p, "fireAnimated", fireAnimated);
            portalAnimated = getBool(p, "portalAnimated", portalAnimated);
            redstoneAnimated = getBool(p, "redstoneAnimated", redstoneAnimated);
            explosionAnimated = getBool(p, "explosionAnimated", explosionAnimated);
            flameAnimated = getBool(p, "flameAnimated", flameAnimated);
            smokeAnimated = getBool(p, "smokeAnimated", smokeAnimated);
            voidParticles = getBool(p, "voidParticles", voidParticles);
            waterParticles = getBool(p, "waterParticles", waterParticles);
            rainSplash = getBool(p, "rainSplash", rainSplash);
            portalParticles = getBool(p, "portalParticles", portalParticles);
            potionParticles = getBool(p, "potionParticles", potionParticles);
            drippingWaterLava = getBool(p, "drippingWaterLava", drippingWaterLava);
            terrainAnimated = getBool(p, "terrainAnimated", terrainAnimated);
            texturesAnimated = getBool(p, "texturesAnimated", texturesAnimated);
            fireworkParticles = getBool(p, "fireworkParticles", fireworkParticles);

            lagometer = getBool(p, "lagometer", lagometer);
            debugProfiler = getBool(p, "debugProfiler", debugProfiler);
            showFps = getBool(p, "showFps", showFps);
            weather = getBool(p, "weather", weather);
            timeMode = getInt(p, "timeMode", timeMode);
            fullscreenMode = getInt(p, "fullscreenMode", fullscreenMode);
            autosaveMinutes = getInt(p, "autosaveMinutes", autosaveMinutes);
            screenshotSize = getInt(p, "screenshotSize", screenshotSize);
            showGlErrors = getBool(p, "showGlErrors", showGlErrors);

            selectedShader = p.getProperty("selectedShader", selectedShader);
            shaderAntialiasing = getInt(p, "shaderAntialiasing", shaderAntialiasing);
            shaderNormalMap = getBool(p, "shaderNormalMap", shaderNormalMap);
            shaderSpecularMap = getBool(p, "shaderSpecularMap", shaderSpecularMap);
            shaderRenderQuality = getFloat(p, "shaderRenderQuality", shaderRenderQuality);
            shaderShadowQuality = getFloat(p, "shaderShadowQuality", shaderShadowQuality);
            shaderHandDepth = getFloat(p, "shaderHandDepth", shaderHandDepth);
            shaderOldHandLight = getInt(p, "shaderOldHandLight", shaderOldHandLight);
            shaderOldLighting = getInt(p, "shaderOldLighting", shaderOldLighting);

            limitUnfocusedFps = getBool(p, "limitUnfocusedFps", limitUnfocusedFps);
            maxUnfocusedFps = getInt(p, "maxUnfocusedFps", maxUnfocusedFps);
            limitMenuFps = getBool(p, "limitMenuFps", limitMenuFps);
            maxMenuFps = getInt(p, "maxMenuFps", maxMenuFps);
            entityDistance = getInt(p, "entityDistance", entityDistance);
            tileEntityDistance = getInt(p, "tileEntityDistance", tileEntityDistance);
        } catch (Throwable ex) {
            OptimizerDebug.log("config load error: " + ex);
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    public void save() {
        if (configFile == null) {
            OptimizerDebug.log("config save skipped: null configFile");
            return;
        }
        Properties p = new Properties();
        p.setProperty("smoothLightingLevel", String.valueOf(smoothLightingLevel));
        p.setProperty("dynamicLights", String.valueOf(dynamicLights));
        p.setProperty("dynamicFov", String.valueOf(dynamicFov));

        p.setProperty("cloudsMode", String.valueOf(cloudsMode));
        p.setProperty("cloudHeight", String.valueOf(cloudHeight));
        p.setProperty("treesMode", String.valueOf(treesMode));
        p.setProperty("rainSnowMode", String.valueOf(rainSnowMode));
        p.setProperty("sky", String.valueOf(sky));
        p.setProperty("stars", String.valueOf(stars));
        p.setProperty("sunAndMoon", String.valueOf(sunAndMoon));
        p.setProperty("showCapes", String.valueOf(showCapes));
        p.setProperty("fogMode", String.valueOf(fogMode));
        p.setProperty("fogStart", String.valueOf(fogStart));
        p.setProperty("translucentBlocks", String.valueOf(translucentBlocks));
        p.setProperty("droppedItems", String.valueOf(droppedItems));
        p.setProperty("entityShadows", String.valueOf(entityShadows));
        p.setProperty("vignetteMode", String.valueOf(vignetteMode));
        p.setProperty("alternateBlocks", String.valueOf(alternateBlocks));
        p.setProperty("swampColors", String.valueOf(swampColors));
        p.setProperty("smoothBiomes", String.valueOf(smoothBiomes));

        p.setProperty("mipmapType", String.valueOf(mipmapType));
        p.setProperty("anisotropicFiltering", String.valueOf(anisotropicFiltering));
        p.setProperty("clearWater", String.valueOf(clearWater));
        p.setProperty("randomEntities", String.valueOf(randomEntities));
        p.setProperty("betterGrass", String.valueOf(betterGrass));
        p.setProperty("betterSnow", String.valueOf(betterSnow));
        p.setProperty("customFonts", String.valueOf(customFonts));
        p.setProperty("customColors", String.valueOf(customColors));
        p.setProperty("connectedTextures", String.valueOf(connectedTextures));
        p.setProperty("naturalTextures", String.valueOf(naturalTextures));
        p.setProperty("customSky", String.valueOf(customSky));
        p.setProperty("customItems", String.valueOf(customItems));
        p.setProperty("customEntityModels", String.valueOf(customEntityModels));
        p.setProperty("customGuis", String.valueOf(customGuis));
        p.setProperty("emissiveTextures", String.valueOf(emissiveTextures));

        p.setProperty("smoothFps", String.valueOf(smoothFps));
        p.setProperty("smoothWorld", String.valueOf(smoothWorld));
        p.setProperty("fastRender", String.valueOf(fastRender));
        p.setProperty("fastMath", String.valueOf(fastMath));
        p.setProperty("chunkUpdates", String.valueOf(chunkUpdates));
        p.setProperty("dynamicUpdates", String.valueOf(dynamicUpdates));
        p.setProperty("renderRegions", String.valueOf(renderRegions));
        p.setProperty("lazyChunkLoading", String.valueOf(lazyChunkLoading));
        p.setProperty("smartAnimations", String.valueOf(smartAnimations));

        p.setProperty("waterAnimated", String.valueOf(waterAnimated));
        p.setProperty("lavaAnimated", String.valueOf(lavaAnimated));
        p.setProperty("fireAnimated", String.valueOf(fireAnimated));
        p.setProperty("portalAnimated", String.valueOf(portalAnimated));
        p.setProperty("redstoneAnimated", String.valueOf(redstoneAnimated));
        p.setProperty("explosionAnimated", String.valueOf(explosionAnimated));
        p.setProperty("flameAnimated", String.valueOf(flameAnimated));
        p.setProperty("smokeAnimated", String.valueOf(smokeAnimated));
        p.setProperty("voidParticles", String.valueOf(voidParticles));
        p.setProperty("waterParticles", String.valueOf(waterParticles));
        p.setProperty("rainSplash", String.valueOf(rainSplash));
        p.setProperty("portalParticles", String.valueOf(portalParticles));
        p.setProperty("potionParticles", String.valueOf(potionParticles));
        p.setProperty("drippingWaterLava", String.valueOf(drippingWaterLava));
        p.setProperty("terrainAnimated", String.valueOf(terrainAnimated));
        p.setProperty("texturesAnimated", String.valueOf(texturesAnimated));
        p.setProperty("fireworkParticles", String.valueOf(fireworkParticles));

        p.setProperty("lagometer", String.valueOf(lagometer));
        p.setProperty("debugProfiler", String.valueOf(debugProfiler));
        p.setProperty("showFps", String.valueOf(showFps));
        p.setProperty("weather", String.valueOf(weather));
        p.setProperty("timeMode", String.valueOf(timeMode));
        p.setProperty("fullscreenMode", String.valueOf(fullscreenMode));
        p.setProperty("autosaveMinutes", String.valueOf(autosaveMinutes));
        p.setProperty("screenshotSize", String.valueOf(screenshotSize));
        p.setProperty("showGlErrors", String.valueOf(showGlErrors));

        p.setProperty("selectedShader", selectedShader == null ? "OFF" : selectedShader);
        p.setProperty("shaderAntialiasing", String.valueOf(shaderAntialiasing));
        p.setProperty("shaderNormalMap", String.valueOf(shaderNormalMap));
        p.setProperty("shaderSpecularMap", String.valueOf(shaderSpecularMap));
        p.setProperty("shaderRenderQuality", String.valueOf(shaderRenderQuality));
        p.setProperty("shaderShadowQuality", String.valueOf(shaderShadowQuality));
        p.setProperty("shaderHandDepth", String.valueOf(shaderHandDepth));
        p.setProperty("shaderOldHandLight", String.valueOf(shaderOldHandLight));
        p.setProperty("shaderOldLighting", String.valueOf(shaderOldLighting));

        p.setProperty("limitUnfocusedFps", String.valueOf(limitUnfocusedFps));
        p.setProperty("maxUnfocusedFps", String.valueOf(maxUnfocusedFps));
        p.setProperty("limitMenuFps", String.valueOf(limitMenuFps));
        p.setProperty("maxMenuFps", String.valueOf(maxMenuFps));
        p.setProperty("entityDistance", String.valueOf(entityDistance));
        p.setProperty("tileEntityDistance", String.valueOf(tileEntityDistance));

        File temp = new File(configFile.getPath() + ".tmp");
        FileOutputStream out = null;
        try {
            File parent = configFile.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            out = new FileOutputStream(temp);
            p.store(out, "Com-Optimizer");
            out.close();
            out = null;
            Files.move(temp.toPath(), configFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (Throwable ex) {
            OptimizerDebug.log("config save error: " + ex);
        } finally {
            if (out != null) {
                try {
                    out.close();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    public void setAllAnimations(boolean enabled) {
        waterAnimated = enabled;
        lavaAnimated = enabled;
        fireAnimated = enabled;
        portalAnimated = enabled;
        redstoneAnimated = enabled;
        explosionAnimated = enabled;
        flameAnimated = enabled;
        smokeAnimated = enabled;
        voidParticles = enabled;
        waterParticles = enabled;
        rainSplash = enabled;
        portalParticles = enabled;
        potionParticles = enabled;
        drippingWaterLava = enabled;
        terrainAnimated = enabled;
        texturesAnimated = enabled;
        fireworkParticles = enabled;
        save();
    }

    public void resetVideoSettings() {
        File prev = this.configFile;
        OptimizerConfig fresh = new OptimizerConfig();
        smoothLightingLevel = fresh.smoothLightingLevel;
        dynamicLights = fresh.dynamicLights;
        dynamicFov = fresh.dynamicFov;
        cloudsMode = fresh.cloudsMode;
        cloudHeight = fresh.cloudHeight;
        treesMode = fresh.treesMode;
        rainSnowMode = fresh.rainSnowMode;
        sky = fresh.sky;
        stars = fresh.stars;
        sunAndMoon = fresh.sunAndMoon;
        showCapes = fresh.showCapes;
        fogMode = fresh.fogMode;
        fogStart = fresh.fogStart;
        translucentBlocks = fresh.translucentBlocks;
        droppedItems = fresh.droppedItems;
        entityShadows = fresh.entityShadows;
        vignetteMode = fresh.vignetteMode;
        alternateBlocks = fresh.alternateBlocks;
        swampColors = fresh.swampColors;
        smoothBiomes = fresh.smoothBiomes;
        mipmapType = fresh.mipmapType;
        anisotropicFiltering = fresh.anisotropicFiltering;
        clearWater = fresh.clearWater;
        randomEntities = fresh.randomEntities;
        betterGrass = fresh.betterGrass;
        betterSnow = fresh.betterSnow;
        customFonts = fresh.customFonts;
        customColors = fresh.customColors;
        connectedTextures = fresh.connectedTextures;
        naturalTextures = fresh.naturalTextures;
        customSky = fresh.customSky;
        customItems = fresh.customItems;
        customEntityModels = fresh.customEntityModels;
        customGuis = fresh.customGuis;
        emissiveTextures = fresh.emissiveTextures;
        smoothFps = fresh.smoothFps;
        smoothWorld = fresh.smoothWorld;
        fastRender = fresh.fastRender;
        fastMath = fresh.fastMath;
        chunkUpdates = fresh.chunkUpdates;
        dynamicUpdates = fresh.dynamicUpdates;
        renderRegions = fresh.renderRegions;
        lazyChunkLoading = fresh.lazyChunkLoading;
        smartAnimations = fresh.smartAnimations;
        setAllAnimations(true);
        lagometer = fresh.lagometer;
        debugProfiler = fresh.debugProfiler;
        showFps = fresh.showFps;
        weather = fresh.weather;
        timeMode = fresh.timeMode;
        fullscreenMode = fresh.fullscreenMode;
        autosaveMinutes = fresh.autosaveMinutes;
        screenshotSize = fresh.screenshotSize;
        showGlErrors = fresh.showGlErrors;
        this.configFile = prev;
        save();
    }

    private static boolean getBool(Properties p, String key, boolean def) {
        String v = p.getProperty(key);
        return v == null ? def : Boolean.parseBoolean(v.trim());
    }

    private static int getInt(Properties p, String key, int def) {
        String v = p.getProperty(key);
        if (v == null) {
            return def;
        }
        try {
            return Integer.parseInt(v.trim());
        } catch (NumberFormatException ex) {
            return def;
        }
    }

    private static float getFloat(Properties p, String key, float def) {
        String v = p.getProperty(key);
        if (v == null) {
            return def;
        }
        try {
            return Float.parseFloat(v.trim());
        } catch (NumberFormatException ex) {
            return def;
        }
    }
}