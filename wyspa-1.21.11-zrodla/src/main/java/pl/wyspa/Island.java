package pl.wyspa;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class Island {
    private static float width = 90, height = 28;
    private static long last = System.nanoTime();

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - last) / 1_000_000_000f);
        last = now;
        if (mc.options.hideGui || mc.screen instanceof PanelScreen) return;

        boolean on = Spotify.playing;
        String title = Spotify.title, artist = Spotify.artist;
        int targetW = on ? Math.min(340, Math.max(200, Math.max(Draw.width(title), Draw.width(artist)) + 72)) : 90;
        float k = 1 - (float) Math.exp(-12 * dt);
        width += (targetW - width) * k;
        height += ((on ? 48 : 28) - height) * k;

        int w = Math.round(width), h = Math.round(height);
        Draw.begin(g);
        int x = ((int) (g.guiWidth() * Draw.factor()) - w) / 2, y = 8;
        Draw.shadow(g, x, y, w, h, h / 2);
        Draw.round(g, x, y, w, h, h / 2, 0xF5000000);

        if (on && h > 40) {
            for (int i = 0; i < 4; i++) {
                int bar = 5 + (int) (Math.abs(Math.sin(now / 1.6e8 + i * 1.7)) * 17);
                Draw.round(g, x + 18 + i * 6, y + h / 2 - bar / 2, 4, bar, 2, Theme.current.accent);
            }
            Draw.text(g, title, x + 52, y + 9, w - 66, 0xFFFFFFFF);
            Draw.text(g, artist, x + 52, y + 26, w - 66, 0xFF9A9AA8);
        } else if (!on) {
            String fps = mc.getFps() + " FPS";
            Draw.center(g, fps, x + w / 2, y + 8, 0xFFFFFFFF);
        }
        Draw.end(g);
    }
}
