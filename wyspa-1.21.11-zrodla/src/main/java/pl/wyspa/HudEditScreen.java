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
        Draw.center(g, "Przeciągnij wyspę w dowolne miejsce", cx, screenH() / 2 - 20, 0xFFFFFFFF);
        Draw.center(g, "Kółko myszy zmienia rozmiar: " + Math.round(Theme.hudScale * 100) + "%", cx,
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
                if (i == 1) { Theme.hudX = 0.5f; Theme.hudY = 0.01f; Theme.hudScale = 1f; Theme.island = true; }
                if (i == 2) Theme.island = !Theme.island;
                return true;
            }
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
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double dx, double dy) {
        Theme.hudScale = Math.max(0.6f, Math.min(1.8f, Theme.hudScale + (float) Math.signum(dy) * 0.1f));
        return true;
    }

    @Override
    public void removed() { Theme.save(); }

    @Override
    public void onClose() { minecraft.setScreen(parent); }
}
