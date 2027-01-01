package dev.elistrr.optimizer.v1_7_10.mixin;

import dev.elistrr.optimizer.CustomFontsManager;
import dev.elistrr.optimizer.TextCache;
import dev.elistrr.optimizer.TextFont;
import dev.elistrr.optimizer.v1_7_10.FontAccess;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "bbu", remap = false)
public abstract class FontRendererMixin implements TextFont {
    @Shadow
    private int[] d;
    @Shadow
    public int a;
    @Shadow
    private byte[] e;
    @Shadow
    private int[] f;
    @Shadow
    private float i;
    @Shadow
    private float j;
    @Shadow
    private boolean k;
    @Shadow
    private float m;
    @Shadow
    private float n;
    @Shadow
    private float o;
    @Shadow
    private float p;
    @Shadow
    private int q;
    @Shadow
    private boolean r;
    @Shadow
    private boolean s;
    @Shadow
    private boolean t;
    @Shadow
    private boolean u;
    @Shadow
    private boolean v;
    private TextCache optTexts;

    @Shadow
    private void b(int page) {
    }

    @Inject(method = "a(Lbqy;)V", at = @At("RETURN"), remap = false)
    private void optApplyCustomFontWidths(@Coerce Object rm, CallbackInfo ci) {
        CustomFontsManager.applyToWidths(d);
        if (optTexts != null) {
            optTexts.clear();
        }
    }

    @Inject(method = "a(Ljava/lang/String;Z)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void optDrawText(String text, boolean shadow, CallbackInfo ci) throws Throwable {
        if (r) {
            return;
        }
        if (optTexts == null) {
            optTexts = new TextCache(this, d, e, f);
        }
        int flags = (shadow ? TextCache.SHADOW : 0)
            | (k ? TextCache.UNICODE : 0)
            | (s ? TextCache.BOLD : 0)
            | (v ? TextCache.STRIKE : 0)
            | (u ? TextCache.UNDERLINE : 0)
            | (t ? TextCache.ITALIC : 0);
        TextCache texts = optTexts;
        if (!texts.draw(text, flags, a, i, j, m, n, o, p)) {
            return;
        }
        i += texts.advance;
        s = (texts.styles & TextCache.BOLD) != 0;
        v = (texts.styles & TextCache.STRIKE) != 0;
        u = (texts.styles & TextCache.UNDERLINE) != 0;
        t = (texts.styles & TextCache.ITALIC) != 0;
        if (texts.colored) {
            if (texts.lastCode != TextCache.START_COLOR) {
                q = texts.lastCode;
            }
            if (texts.endColor == TextCache.START_COLOR) {
                optColor(m, n, o, p);
            } else {
                int color = texts.endColor;
                optColor((color >> 16) / 255.0f, (color >> 8 & 255) / 255.0f, (color & 255) / 255.0f, p);
            }
        }
        ci.cancel();
    }

    private static void optColor(float r, float g, float b, float a) throws Throwable {
        GL11.glColor4f(r, g, b, a);
    }

    @Override
    public void optBindPage(int page) throws Throwable {
        if (page == TextCache.ASCII_PAGE) {
            FontAccess.bindAscii(this);
        } else {
            b(page);
        }
    }

    @Override
    public void optTextureOn() {
        GL11.glEnable(GL11.GL_TEXTURE_2D);
    }
}