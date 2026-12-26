package dev.elistrr.optimizer;

public final class AnimationFilter {
    private AnimationFilter() {
    }

    public static boolean shouldAnimateSprite(String iconName, OptimizerConfig cfg) {
        if (iconName == null) {
            return cfg.terrainAnimated || cfg.texturesAnimated;
        }
        String lower = iconName.toLowerCase();
        boolean isBlock = lower.startsWith("minecraft:blocks/") || lower.startsWith("blocks/");
        boolean isItem = lower.startsWith("minecraft:items/") || lower.startsWith("items/");
        if (isBlock && !cfg.terrainAnimated) {
            return false;
        }
        if (isItem && !cfg.texturesAnimated) {
            return false;
        }
        if (!isBlock && !isItem && !cfg.terrainAnimated && !cfg.texturesAnimated) {
            return false;
        }
        if (lower.contains("water_")) {
            return cfg.waterAnimated;
        }
        if (lower.contains("lava_")) {
            return cfg.lavaAnimated;
        }
        if (lower.contains("fire_layer")) {
            return cfg.fireAnimated;
        }
        if (lower.contains("portal")) {
            return cfg.portalAnimated;
        }
        if (lower.contains("redstone")) {
            return cfg.redstoneAnimated;
        }
        if (cfg.smartAnimations && isItem && !lower.contains("compass") && !lower.contains("clock")) {
            return false;
        }
        return true;
    }

    public static boolean shouldSpawnParticleId(int id, OptimizerConfig cfg) {
        switch (id) {
            case 0:
            case 1:
            case 2:
                return cfg.explosionAnimated;
            case 3:
                return cfg.fireworkParticles;
            case 4:
            case 5:
            case 6:
            case 7:
                return cfg.waterParticles;
            case 8:
            case 22:
                return cfg.voidParticles;
            case 11:
            case 12:
                return cfg.smokeAnimated;
            case 13:
            case 14:
            case 15:
            case 16:
            case 17:
                return cfg.potionParticles;
            case 18:
            case 19:
                return cfg.drippingWaterLava;
            case 24:
                return cfg.portalParticles;
            case 26:
                return cfg.flameAnimated;
            case 27:
                return cfg.lavaAnimated;
            case 30:
                return cfg.redstoneAnimated;
            case 39:
                return cfg.rainSplash;
            default:
                return true;
        }
    }

    public static boolean shouldSpawnParticleName(String name, OptimizerConfig cfg) {
        if (name == null) {
            return true;
        }
        if ("explode".equals(name) || "largeexplode".equals(name) || "hugeexplosion".equals(name)) {
            return cfg.explosionAnimated;
        }
        if ("fireworksSpark".equals(name)) {
            return cfg.fireworkParticles;
        }
        if ("bubble".equals(name) || "splash".equals(name) || "wake".equals(name) || "suspended".equals(name)) {
            return cfg.waterParticles;
        }
        if ("depthsuspend".equals(name) || "townaura".equals(name)) {
            return cfg.voidParticles;
        }
        if ("smoke".equals(name) || "largesmoke".equals(name)) {
            return cfg.smokeAnimated;
        }
        if ("spell".equals(name) || "instantSpell".equals(name) || "mobSpell".equals(name) || "mobSpellAmbient".equals(name) || "witchMagic".equals(name)) {
            return cfg.potionParticles;
        }
        if ("dripWater".equals(name) || "dripLava".equals(name)) {
            return cfg.drippingWaterLava;
        }
        if ("portal".equals(name)) {
            return cfg.portalParticles;
        }
        if ("flame".equals(name)) {
            return cfg.flameAnimated;
        }
        if ("lava".equals(name)) {
            return cfg.lavaAnimated;
        }
        if ("reddust".equals(name)) {
            return cfg.redstoneAnimated;
        }
        if ("rain".equals(name)) {
            return cfg.rainSplash;
        }
        return true;
    }
}