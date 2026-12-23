package pl.wyspa;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

public final class Draw {
    public static void round(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
        r = Math.min(r, Math.min(w, h) / 2);
        for (int i = 0; i < r; i++) {
            double d = r - i - 0.5;
            int inset = r - (int) Math.round(Math.sqrt(r * r - d * d));
            g.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            g.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, color);
        }
        g.fill(x, y + r, x + w, y + h - r, color);
    }

    public static void text(GuiGraphics g, Font font, String s, int x, int y, int maxWidth, int color) {
        if (font.width(s) > maxWidth) s = font.plainSubstrByWidth(s, Math.max(0, maxWidth - font.width("..."))) + "...";
        g.drawString(font, s, x, y, color, false);
    }
}
