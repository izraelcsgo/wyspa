package pl.wyspa;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Przeciąganie Dynamic Island myszką, kółko zmienia rozmiar. */
public class HudEditScreen extends Screen {
    private static final String[] LABELS = {"Gotowe", "Resetuj", "Wyspa: wł/wył"};
    private static final int BW = 130, BH = 36, GAP = 10;
    private final Screen parent;
    private boolean dragging;
    private Hud.Element held;
    private double grabX, grabY;

    public HudEditScreen(Screen parent) {
        super(Component.literal("Edytuj HUD"));
        this.parent = parent;
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) { }

    private int screenW() { return (int) (width * Draw.factor()); }
    private int screenH() { return (int) (height * Draw.factor()); }
    private int buttonX(int i) { return screenW() / 2 - (3 * BW + 2 * GAP) / 2 + i * (BW + GAP); }
    private int buttonY() { return screenH() / 2 + 20; }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        Theme th = Theme.current;
        g.fill(0, 0, width, height, 0x88000000);
        Draw.begin(g);
        int cx = screenW() / 2;
        if (dragging && Math.abs(Theme.hudX - 0.5f) < 0.001f) g.fill(cx, 0, cx + 1, screenH(), th.accent);
        if (Theme.island) {
            Island.draw(g, true);
        }
        Hud.drawElements(g, true);
        Draw.center(g, "Przeciągnij element w dowolne miejsce", cx, screenH() / 2 - 20, 0xFFFFFFFF);
        Draw.center(g, "Kółko myszy zmienia rozmiar elementu pod kursorem", cx,
                screenH() / 2 - 2, 0xFFBBBBBB);
        for (int i = 0; i < LABELS.length; i++) {
            Draw.round(g, buttonX(i), buttonY(), BW, BH, 18, i == 0 ? th.accent : th.card);
            Draw.center(g, LABELS[i], buttonX(i) + BW / 2, buttonY() + 14, i == 0 ? 0xFFFFFFFF : th.text);
        }
        Draw.end(g);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != 0) return false;
        double x = event.x() * Draw.factor(), y = event.y() * Draw.factor();
        for (int i = 0; i < LABELS.length; i++) {
            if (x >= buttonX(i) && x < buttonX(i) + BW && y >= buttonY() && y < buttonY() + BH) {
                if (i == 0) onClose();
                if (i == 1) {
                    Hud.FPS.x = 0.01f; Hud.FPS.y = 0.02f; Hud.ARMOR.x = 0.01f; Hud.ARMOR.y = 0.4f;
                    Hud.TARGET.x = 0.57f; Hud.TARGET.y = 0.58f;
                    for (Hud.Element e : Hud.ALL) e.scale = 1;
                }
                if (i == 1) { Theme.hudX = 0.5f; Theme.hudY = 0.01f; Theme.hudScale = 1f; Theme.island = true; }
                if (i == 2) Theme.island = !Theme.island;
                return true;
            }
        }
        Hud.Element e = under(x, y);
        if (e != null) {
            held = e;
            grabX = x - e.bounds[0];
            grabY = y - e.bounds[1];
            return true;
        }
        int[] b = Island.bounds;
        if (Theme.island && x >= b[0] && x < b[0] + b[2] && y >= b[1] && y < b[1] + b[3]) {
            dragging = true;
            grabX = x - (b[0] + b[2] / 2.0);
            grabY = y - b[1];
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (held != null) {
            held.x = (float) Math.max(0, Math.min(1, (event.x() * Draw.factor() - grabX) / screenW()));
            held.y = (float) Math.max(0, Math.min(1, (event.y() * Draw.factor() - grabY) / screenH()));
            return true;
        }
        if (!dragging) return false;
        double cx = event.x() * Draw.factor() - grabX, top = event.y() * Draw.factor() - grabY;
        if (Math.abs(cx - screenW() / 2.0) < 12) cx = screenW() / 2.0;
        Theme.hudX = (float) Math.max(0, Math.min(1, cx / screenW()));
        Theme.hudY = (float) Math.max(0, Math.min(1, top / screenH()));
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = false;
        held = null;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double dx, double dy) {
        Hud.Element e = under(mouseX * Draw.factor(), mouseY * Draw.factor());
        if (e != null) {
            e.scale = Math.max(0.6f, Math.min(1.8f, e.scale + (float) Math.signum(dy) * 0.1f));
            return true;
        }
        Theme.hudScale = Math.max(0.6f, Math.min(1.8f, Theme.hudScale + (float) Math.signum(dy) * 0.1f));
        return true;
    }

    @Override
    public void removed() { Theme.save(); Hud.save(); }

    private Hud.Element under(double x, double y) {
        boolean[] on = {Hud.fps, Hud.armor, Hud.card};
        for (int i = 0; i < Hud.ALL.length; i++) {
            int[] b = Hud.ALL[i].bounds;
            if (on[i] && x >= b[0] && x < b[0] + b[2] && y >= b[1] && y < b[1] + b[3]) return Hud.ALL[i];
        }
        return null;
    }

    @Override
    public void onClose() { minecraft.setScreen(parent); }
}
