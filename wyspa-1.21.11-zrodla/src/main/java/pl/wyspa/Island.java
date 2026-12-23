package pl.wyspa;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class Island {
    private static float width = 96, height = 30;
    private static long last = System.nanoTime();
    /** Ostatnie położenie (jednostki rysowania): x, y, szerokość, wysokość. */
    static final int[] bounds = new int[4];

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || !Theme.island) return;
        if (mc.screen instanceof PanelScreen || mc.screen instanceof HudEditScreen) return;
        Draw.begin(g);
        draw(g, false);
        Draw.end(g);
    }

    /** Wywoływać między Draw.begin i Draw.end. preview = zawsze rozwinięta. */
    static void draw(GuiGraphics g, boolean preview) {
        Minecraft mc = Minecraft.getInstance();
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - last) / 1_000_000_000f);
        last = now;

        boolean on = Spotify.playing || preview;
        String title = Spotify.playing ? Spotify.title : "Tytuł utworu";
        String artist = Spotify.playing ? Spotify.artist : "Wykonawca";
        String fps = mc.getFps() + " FPS";
        int targetW = on ? Math.min(340, Math.max(210, Math.max(Draw.width(title), Draw.width(artist)) + 78))
                : Draw.width(fps) + 40;
        float k = 1 - (float) Math.exp(-12 * dt);
        width += (targetW - width) * k;
        height += ((on ? 50 : 30) - height) * k;

        int w = Math.round(width), h = Math.round(height);
        float s = Theme.hudScale;
        int screenW = (int) (mc.getWindow().getGuiScaledWidth() * Draw.factor());
        int screenH = (int) (mc.getWindow().getGuiScaledHeight() * Draw.factor());
        int realW = Math.round(w * s), realH = Math.round(h * s);
        int x = Math.max(4, Math.min(screenW - realW - 4, Math.round(Theme.hudX * screenW - realW / 2f)));
        int y = Math.max(4, Math.min(screenH - realH - 4, Math.round(Theme.hudY * screenH)));
        bounds[0] = x; bounds[1] = y; bounds[2] = realW; bounds[3] = realH;

        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(s, s);
        Draw.shadow(g, 0, 0, w, h, h / 2);
        Draw.round(g, 0, 0, w, h, h / 2, 0xF5000000);
        if (on && h > 42) {
            for (int i = 0; i < 4; i++) {
                int bar = 5 + (int) (Math.abs(Math.sin(now / 1.6e8 + i * 1.7)) * 17);
                Draw.round(g, 20 + i * 6, h / 2 - bar / 2, 4, bar, 2, Theme.current.accent);
            }
            Draw.text(g, title, 56, 13, w - 74, 0xFFFFFFFF);
            Draw.text(g, artist, 56, 30, w - 74, 0xFF9A9AA8);
        } else if (!on) {
            Draw.center(g, fps, w / 2, h / 2 - 4, 0xFFFFFFFF);
        }
        g.pose().popMatrix();
    }
}
