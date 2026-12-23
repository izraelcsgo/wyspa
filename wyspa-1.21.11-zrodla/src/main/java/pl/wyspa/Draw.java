package pl.wyspa;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

/** Rysowanie w pikselach ekranu (niezależnie od skali GUI). */
public final class Draw {
    public static int unit() { return Minecraft.getInstance().getWindow().getHeight() >= 1300 ? 2 : 1; }

    /** Przelicznik: współrzędne GUI -> nasze jednostki. */
    public static double factor() { return (double) Minecraft.getInstance().getWindow().getGuiScale() / unit(); }

    public static void begin(GuiGraphics g) {
        float s = (float) (1 / factor());
        g.pose().pushMatrix();
        g.pose().scale(s, s);
    }

    public static void end(GuiGraphics g) { g.pose().popMatrix(); }

    private static int alpha(int color, double a) {
        return ((int) ((color >>> 24) * a) << 24) | (color & 0xFFFFFF);
    }

    /** Zaokrąglony prostokąt z wygładzonymi krawędziami. */
    public static void round(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
        r = Math.min(r, Math.min(w, h) / 2);
        for (int j = 0; j < r; j++) {
            double dy = r - j - 0.5;
            int solid = r;
            for (int i = 0; i < r; i++) {
                double dx = r - i - 0.5;
                double cover = Math.max(0, Math.min(1, r - Math.sqrt(dx * dx + dy * dy) + 0.5));
                if (cover >= 1) { solid = i; break; }
                if (cover > 0) {
                    int c = alpha(color, cover);
                    int right = x + w - 1 - i, bottom = y + h - 1 - j;
                    g.fill(x + i, y + j, x + i + 1, y + j + 1, c);
                    g.fill(right, y + j, right + 1, y + j + 1, c);
                    g.fill(x + i, bottom, x + i + 1, bottom + 1, c);
                    g.fill(right, bottom, right + 1, bottom + 1, c);
                }
            }
            g.fill(x + solid, y + j, x + w - solid, y + j + 1, color);
            g.fill(x + solid, y + h - 1 - j, x + w - solid, y + h - j, color);
        }
        g.fill(x, y + r, x + w, y + h - r, color);
    }

    public static void shadow(GuiGraphics g, int x, int y, int w, int h, int r) {
        for (int i = 14; i > 0; i -= 2) round(g, x - i, y - i + 6, w + i * 2, h + i * 2, r + i, 0x0C000000);
    }

    private static Component styled(String font, String s) {
        Identifier id = Identifier.fromNamespaceAndPath("wyspa", font + unit());
        return Component.literal(s).withStyle(Style.EMPTY.withFont(new FontDescription.Resource(id)));
    }

    public static int width(String s) { return Minecraft.getInstance().font.width(styled("ui", s)); }

    public static void text(GuiGraphics g, String s, int x, int y, int maxWidth, int color) {
        if (width(s) > maxWidth) {
            while (!s.isEmpty() && width(s + "...") > maxWidth) s = s.substring(0, s.length() - 1);
            s += "...";
        }
        g.drawString(Minecraft.getInstance().font, styled("ui", s), x, y + 2, color, false);
    }

    public static void center(GuiGraphics g, String s, int cx, int y, int color) {
        text(g, s, cx - width(s) / 2, y, 1000, color);
    }

    public static void big(GuiGraphics g, String s, int x, int y, int color) {
        g.drawString(Minecraft.getInstance().font, styled("big", s), x, y + 11, color, false);
    }
}
