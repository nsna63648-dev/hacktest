package com.voidclient.gui;

import com.voidclient.module.ClientModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Small immediate-mode drawing helpers + theme colours. Everything honours the global {@link #alpha}. */
public final class Render {
    // ---- theme (ARGB) ----
    public static final int BG_PANEL   = 0xE6121216;
    public static final int BG_HEADER  = 0xF01A1A21;
    public static final int BG_ROW_HOV = 0x2EFFFFFF;
    public static final int BG_FIELD   = 0xFF1E1E26;
    public static final int LINE       = 0xFF2C2C36;
    public static final int WHITE      = 0xFFF4F4F8;
    public static final int GRAY       = 0xFF9A9AA8;
    public static final int DARK_GRAY  = 0xFF55555F;
    public static final int VIOLET     = 0xFFA78BFA;

    public static final int FONT_H = 9;

    /** Global alpha multiplier (used by open/close animation). */
    public static float alpha = 1f;

    private static final Identifier FONT_ID = Identifier.of("voidclient", "ui");
    private static Style styleCustom;

    private Render() {}

    private static Style style() {
        if (!ClientModule.customFontOn()) return Style.EMPTY;
        if (styleCustom == null) styleCustom = Style.EMPTY.withFont(new StyleSpriteSource.Font(FONT_ID));
        return styleCustom;
    }

    public static MinecraftClient mc() { return MinecraftClient.getInstance(); }

    public static Text t(String s) { return Text.literal(s).setStyle(style()); }

    public static int a(int argb) {
        int al = (int) (((argb >>> 24) & 0xFF) * alpha);
        return (al << 24) | (argb & 0xFFFFFF);
    }

    public static int withAlpha(int argb, float mul) {
        int al = (int) (((argb >>> 24) & 0xFF) * mul);
        return (al << 24) | (argb & 0xFFFFFF);
    }

    public static int lerp(int c1, int c2, float t) {
        t = Math.max(0, Math.min(1, t));
        int a = (int) (((c1 >>> 24) & 255) + (((c2 >>> 24) & 255) - ((c1 >>> 24) & 255)) * t);
        int r = (int) (((c1 >> 16) & 255) + (((c2 >> 16) & 255) - ((c1 >> 16) & 255)) * t);
        int g = (int) (((c1 >> 8) & 255) + (((c2 >> 8) & 255) - ((c1 >> 8) & 255)) * t);
        int b = (int) ((c1 & 255) + ((c2 & 255) - (c1 & 255)) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static void rect(DrawContext c, int x, int y, int w, int h, int col) {
        if (w <= 0 || h <= 0) return;
        int ac = a(col);
        if ((ac >>> 24) == 0) return;
        c.fill(x, y, x + w, y + h, ac);
    }

    /** Rect with 1px cut corners (cheap rounded look). */
    public static void rrect(DrawContext c, int x, int y, int w, int h, int col) {
        if (w < 4 || h < 4) { rect(c, x, y, w, h, col); return; }
        rect(c, x + 1, y, w - 2, h, col);
        rect(c, x, y + 1, 1, h - 2, col);
        rect(c, x + w - 1, y + 1, 1, h - 2, col);
    }

    public static void outline(DrawContext c, int x, int y, int w, int h, int col) {
        rect(c, x, y, w, 1, col);
        rect(c, x, y + h - 1, w, 1, col);
        rect(c, x, y + 1, 1, h - 2, col);
        rect(c, x + w - 1, y + 1, 1, h - 2, col);
    }

    public static void dot(DrawContext c, int x, int y, int col) { // 5x5 round dot
        rect(c, x + 1, y, 3, 5, col);
        rect(c, x, y + 1, 5, 3, col);
    }

    public static int width(String s) {
        return mc().textRenderer.getWidth(t(s));
    }

    public static void text(DrawContext c, String s, int x, int y, int col) {
        int ac = a(col);
        if ((ac >>> 24) <= 3) return; // vanilla treats tiny alpha as opaque
        TextRenderer tr = mc().textRenderer;
        c.drawText(tr, t(s), x, y, ac, false);
    }

    public static void textRight(DrawContext c, String s, int rightX, int y, int col) {
        text(c, s, rightX - width(s), y, col);
    }

    public static void textCenter(DrawContext c, String s, int cx, int y, int col) {
        text(c, s, cx - width(s) / 2, y, col);
    }

    public static String fit(String s, int maxW) {
        if (width(s) <= maxW) return s;
        while (s.length() > 1 && width(s + "..") > maxW) s = s.substring(0, s.length() - 1);
        return s + "..";
    }
}
