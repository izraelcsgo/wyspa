package pl.wyspa;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class Island {
    private static float width = 60, height = 14;
    private static long last = System.nanoTime();

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - last) / 1_000_000_000f);
        last = now;
        if (mc.options.hideGui || mc.screen instanceof PanelScreen) return;

        boolean on = Spotify.playing;
        String title = Spotify.title, artist = Spotify.artist;
        int targetW = on ? Math.min(220, Math.max(120, Math.max(mc.font.width(title), mc.font.width(artist)) + 56)) : 60;
        float k = 1 - (float) Math.exp(-12 * dt);
        width += (targetW - width) * k;
        height += ((on ? 28 : 14) - height) * k;

        int w = Math.round(width), h = Math.round(height);
        int x = (g.guiWidth() - w) / 2, y = 4;
        Draw.round(g, x, y, w, h, h / 2, 0xF5000000);

        if (on && h > 24) {
            for (int i = 0; i < 4; i++) {
                int bar = 3 + (int) (Math.abs(Math.sin(now / 1.6e8 + i * 1.7)) * 10);
                g.fill(x + 12 + i * 4, y + h / 2 - bar / 2, x + 14 + i * 4, y + h / 2 + (bar + 1) / 2, Theme.current.accent);
            }
            Draw.text(g, mc.font, title, x + 36, y + 5, w - 46, 0xFFFFFFFF);
            Draw.text(g, mc.font, artist, x + 36, y + 16, w - 46, 0xFF9A9AA8);
        } else if (!on) {
            String fps = mc.getFps() + " FPS";
            g.drawString(mc.font, fps, x + (w - mc.font.width(fps)) / 2, y + 3, 0xFFFFFFFF, false);
        }
    }
}
