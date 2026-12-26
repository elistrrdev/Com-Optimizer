package dev.elistrr.optimizer;

import org.lwjgl.opengl.EXTTextureFilterAnisotropic;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GLContext;

public final class TextureQuality {
    private static int lastMipmapType = -1;
    private static int lastAniso = -1;
    private static int lastTexId = -1;
    private static Boolean anisoSupported;
    private static float maxAniso = 1.0f;

    private TextureQuality() {
    }

    public static void applyAtlasFilters(int texId, int mipmapLevels) {
        OptimizerConfig cfg = OptimizerConfig.get();
        int mType = cfg.mipmapType;
        int aniso = cfg.anisotropicFiltering;
        if (texId == lastTexId && mType == lastMipmapType && aniso == lastAniso) {
            return;
        }
        lastTexId = texId;
        lastMipmapType = mType;
        lastAniso = aniso;

        if (texId <= 0) {
            return;
        }
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texId);
        if (mipmapLevels > 0) {
            int minFilter;
            switch (mType) {
                case 1:
                    minFilter = GL11.GL_NEAREST_MIPMAP_LINEAR;
                    break;
                case 2:
                    minFilter = GL11.GL_LINEAR_MIPMAP_NEAREST;
                    break;
                case 3:
                    minFilter = GL11.GL_LINEAR_MIPMAP_LINEAR;
                    break;
                default:
                    minFilter = GL11.GL_NEAREST_MIPMAP_NEAREST;
                    break;
            }
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, minFilter);
        }
        if (anisoSupported == null) {
            try {
                anisoSupported = Boolean.valueOf(GLContext.getCapabilities().GL_EXT_texture_filter_anisotropic);
                if (anisoSupported.booleanValue()) {
                    maxAniso = GL11.glGetFloat(EXTTextureFilterAnisotropic.GL_MAX_TEXTURE_MAX_ANISOTROPY_EXT);
                }
            } catch (Throwable ignored) {
                anisoSupported = Boolean.FALSE;
            }
        }
        if (anisoSupported.booleanValue()) {
            float target = aniso <= 0 ? 1.0f : Math.min(maxAniso, (float) aniso);
            GL11.glTexParameterf(GL11.GL_TEXTURE_2D, EXTTextureFilterAnisotropic.GL_TEXTURE_MAX_ANISOTROPY_EXT, target);
        }
    }

    public static void invalidate() {
        lastTexId = -1;
    }
}