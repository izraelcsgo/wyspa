package pl.wyspa;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.SoundOptionsScreen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.client.gui.screens.options.controls.ControlsScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class PanelScreen extends Screen {
    private static final String[] TABS = {"Profil", "Gracze", "Spotify", "Ustawienia", "Mody", "Motywy"};
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND,
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static int tab = 0;

    private record Button(int x, int y, int w, int h, Runnable action) { }

    private final List<Button> buttons = new ArrayList<>();
    private final long opened = System.currentTimeMillis();
    private EditBox search;
    private String query = "";
    private int scroll, px, py, pw, ph;

    public PanelScreen() { super(Component.literal("Wyspa")); }

    @Override
    protected void init() {
        pw = Math.min(420, width - 16);
        ph = Math.min(240, height - 16);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        search = new EditBox(font, px + 104, py + 14, pw - 120, 12, Component.literal("Szukaj"));
        search.setBordered(false);
        search.setHint(Component.literal("Szukaj..."));
        search.setValue(query);
        search.setResponder(s -> { query = s; scroll = 0; });
        addWidget(search);
        updateSearch();
    }

    private void updateSearch() {
        search.visible = tab == 1 || tab == 4;
        setFocused(search.visible ? search : null);
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) { }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        float t = Math.min(1f, (System.currentTimeMillis() - opened) / 250f);
        float ease = 1 - (1 - t) * (1 - t) * (1 - t);
        g.fill(0, 0, width, height, (int) (120 * ease) << 24);
        buttons.clear();

        g.pose().pushMatrix();
        if (Theme.slide) {
            g.pose().translate(0, (1 - ease) * (height - py));
        } else {
            float s = 0.8f + 0.2f * ease;
            g.pose().translate(width / 2f * (1 - s), height / 2f * (1 - s));
            g.pose().scale(s, s);
        }

        Theme th = Theme.current;
        Draw.round(g, px, py, pw, ph, 12, th.bg);
        for (int i = 0; i < TABS.length; i++) {
            int n = i;
            button(g, px + 8, py + 10 + i * 22, 80, 18, TABS[i], tab == i, mouseX, mouseY,
                    () -> { tab = n; scroll = 0; query = ""; search.setValue(""); updateSearch(); });
        }

        int x = px + 96, y = py + 10, w = pw - 104;
        if (search.visible) {
            Draw.round(g, x, y, w, 18, 8, th.card);
            search.setTextColor(th.text);
            search.render(g, mouseX, mouseY, delta);
        }
        switch (tab) {
            case 0 -> profile(g, x, y, w);
            case 1 -> players(g, x, y + 24, w, mouseX, mouseY);
            case 2 -> spotify(g, x, y, w, mouseX, mouseY);
            case 3 -> settings(g, x, y, w, mouseX, mouseY);
            case 4 -> mods(g, x, y + 24, w);
            default -> themes(g, x, y, w, mouseX, mouseY);
        }
        g.pose().popMatrix();
    }

    private void button(GuiGraphics g, int x, int y, int w, int h, String label, boolean active,
                        int mx, int my, Runnable action) {
        Theme th = Theme.current;
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + h;
        if (hover && !active) Draw.round(g, x - 1, y - 1, w + 2, h + 2, 8, th.accent);
        Draw.round(g, x, y, w, h, 7, active ? th.accent : th.card);
        g.drawString(font, label, x + (w - font.width(label)) / 2, y + (h - 8) / 2,
                active ? 0xFFFFFFFF : th.text, false);
        buttons.add(new Button(x, y, w, h, action));
    }

    private void profile(GuiGraphics g, int x, int y, int w) {
        if (minecraft.player == null) return;
        Theme th = Theme.current;
        Player p = minecraft.player;
        Draw.round(g, x, y, w, 130, 10, th.card);
        PlayerInfo info = minecraft.getConnection().getPlayerInfo(p.getUUID());
        if (info != null) PlayerFaceRenderer.draw(g, info.getSkin(), x + 10, y + 10, 40);
        Draw.text(g, font, minecraft.getUser().getName(), x + 60, y + 14, w - 68, th.text);
        Draw.text(g, font, p.getUUID().toString(), x + 60, y + 28, w - 68, th.dim);
        String[] lines = {
                String.format(Locale.ROOT, "Życie: %.1f / %.1f serc", p.getHealth() / 2, p.getMaxHealth() / 2),
                "Głód: " + p.getFoodData().getFoodLevel() + " / 20",
                "Poziom: " + minecraft.player.experienceLevel,
                "Pozycja: " + p.blockPosition().toShortString()};
        for (int i = 0; i < lines.length; i++) Draw.text(g, font, lines[i], x + 10, y + 60 + i * 16, w - 20, th.text);
    }

    private void players(GuiGraphics g, int x, int y, int w, int mx, int my) {
        if (minecraft.getConnection() == null || minecraft.level == null) return;
        Theme th = Theme.current;
        String q = query.toLowerCase(Locale.ROOT);
        List<PlayerInfo> list = minecraft.getConnection().getOnlinePlayers().stream()
                .filter(i -> i.getProfile().name().toLowerCase(Locale.ROOT).contains(q))
                .sorted(Comparator.comparing((PlayerInfo i) -> i.getProfile().name(), String.CASE_INSENSITIVE_ORDER))
                .toList();
        int rows = Math.max(1, (py + ph - 8 - y) / 36);
        scroll = Math.max(0, Math.min(scroll, list.size() - rows));
        ItemStack tooltip = ItemStack.EMPTY;
        for (int i = scroll; i < Math.min(list.size(), scroll + rows); i++) {
            PlayerInfo info = list.get(i);
            int ry = y + (i - scroll) * 36;
            Draw.round(g, x, ry, w, 33, 8, th.card);
            PlayerFaceRenderer.draw(g, info.getSkin(), x + 6, ry + 6, 20);
            Draw.text(g, font, info.getProfile().name(), x + 32, ry + 6, w - 150, th.text);
            Player p = minecraft.level.getPlayerByUUID(info.getProfile().id());
            if (p == null) {
                Draw.text(g, font, "poza zasięgiem", x + 32, ry + 19, w - 40, th.dim);
                continue;
            }
            Draw.text(g, font, String.format(Locale.ROOT, "❤ %.1f", p.getHealth() / 2), x + 32, ry + 19, 60, 0xFFFF5555);
            for (int s = 0; s < SLOTS.length; s++) {
                ItemStack stack = p.getItemBySlot(SLOTS[s]);
                int ix = x + w - 112 + s * 18, iy = ry + 9;
                Draw.round(g, ix - 1, iy - 1, 18, 18, 4, th.bg);
                if (stack.isEmpty()) continue;
                g.renderItem(stack, ix, iy);
                g.renderItemDecorations(font, stack, ix, iy);
                if (mx >= ix && mx < ix + 16 && my >= iy && my < iy + 16) tooltip = stack;
            }
        }
        if (!tooltip.isEmpty()) g.setTooltipForNextFrame(font, tooltip, mx, my);
        if (list.isEmpty()) Draw.text(g, font, "Brak wyników", x + 4, y + 6, w, th.dim);
    }

    private void spotify(GuiGraphics g, int x, int y, int w, int mx, int my) {
        Theme th = Theme.current;
        Draw.round(g, x, y, w, 80, 10, th.card);
        boolean has = !Spotify.title.isEmpty();
        Draw.text(g, font, has ? Spotify.title : "Włącz muzykę w aplikacji Spotify", x + 10, y + 10, w - 20, th.text);
        Draw.text(g, font, has ? Spotify.artist : "", x + 10, y + 24, w - 20, th.dim);
        int bw = (w - 32) / 3;
        String[] labels = {"<< Wstecz", Spotify.playing ? "Pauza" : "Odtwórz", "Dalej >>"};
        for (int i = 0; i < 3; i++) {
            int action = i;
            button(g, x + 8 + i * (bw + 8), y + 48, bw, 22, labels[i], false, mx, my, () -> Spotify.control(action));
        }
    }

    private void settings(GuiGraphics g, int x, int y, int w, int mx, int my) {
        button(g, x, y, w, 24, "Wszystkie opcje", false, mx, my,
                () -> minecraft.setScreen(new OptionsScreen(this, minecraft.options)));
        button(g, x, y + 30, w, 24, "Grafika", false, mx, my,
                () -> minecraft.setScreen(new VideoSettingsScreen(this, minecraft, minecraft.options)));
        button(g, x, y + 60, w, 24, "Dźwięk", false, mx, my,
                () -> minecraft.setScreen(new SoundOptionsScreen(this, minecraft.options)));
        button(g, x, y + 90, w, 24, "Sterowanie", false, mx, my,
                () -> minecraft.setScreen(new ControlsScreen(this, minecraft.options)));
    }

    private void mods(GuiGraphics g, int x, int y, int w) {
        Theme th = Theme.current;
        String q = query.toLowerCase(Locale.ROOT);
        List<ModMetadata> list = FabricLoader.getInstance().getAllMods().stream()
                .map(m -> m.getMetadata())
                .filter(m -> m.getName().toLowerCase(Locale.ROOT).contains(q))
                .sorted(Comparator.comparing(ModMetadata::getName, String.CASE_INSENSITIVE_ORDER))
                .toList();
        int rows = Math.max(1, (py + ph - 8 - y) / 24);
        scroll = Math.max(0, Math.min(scroll, list.size() - rows));
        for (int i = scroll; i < Math.min(list.size(), scroll + rows); i++) {
            ModMetadata m = list.get(i);
            int ry = y + (i - scroll) * 24;
            Draw.round(g, x, ry, w, 21, 7, th.card);
            Draw.text(g, font, m.getName(), x + 8, ry + 7, w - 100, th.text);
            Draw.text(g, font, m.getVersion().getFriendlyString(), x + w - 86, ry + 7, 80, th.dim);
        }
    }

    private void themes(GuiGraphics g, int x, int y, int w, int mx, int my) {
        Theme[] all = Theme.values();
        for (int i = 0; i < all.length; i++) {
            Theme th = all[i];
            button(g, x, y + i * 28, w, 22, th.label, Theme.current == th, mx, my,
                    () -> { Theme.current = th; Theme.save(); });
            Draw.round(g, x + 8, y + i * 28 + 5, 12, 12, 6, th.accent);
        }
        button(g, x, y + all.length * 28 + 6, w, 22, "Animacja: " + (Theme.slide ? "wysuwanie" : "powiększanie"),
                false, mx, my, () -> { Theme.slide = !Theme.slide; Theme.save(); });
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            for (Button b : List.copyOf(buttons)) {
                if (event.x() >= b.x && event.x() < b.x + b.w && event.y() >= b.y && event.y() < b.y + b.h) {
                    b.action.run();
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        scroll = Math.max(0, scroll - (int) Math.signum(dy));
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (Wyspa.openKey.matches(event)) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }
}
