package pl.wyspa;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.SoundOptionsScreen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.client.gui.screens.options.controls.ControlsScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

public class PanelScreen extends Screen {
    private static final String[] TABS = {"Gracze", "Profil", "Spotify", "Mody", "Ustawienia", "Funkcje"};
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND,
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final int W = 720, H = 440, SIDE = 172;
    private final java.util.Map<Integer, Float> glow = new java.util.HashMap<>();
    private static int tab = 0;

    private record Button(int x, int y, int w, int h, Runnable action) { }

    private final List<Button> buttons = new ArrayList<>();
    private final long opened = System.currentTimeMillis();
    private String query = "";
    private float indicator = -1, frame = 0.2f;
    private long lastFrame = System.nanoTime();
    private int scroll, px, py, mx, my;

    public PanelScreen() { super(Component.literal("Wyspa")); }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        if (minecraft.level != null) renderBlurredBackground(g);
        g.fill(0, 0, width, height, 0x55000000);
    }

    /** Zmniejsza panel, gdy okno gry jest małe. */
    private float fit() {
        double f = Draw.factor();
        return (float) Math.min(1, Math.min(width * f / (W + 20), height * f / (H + 20)));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        double f = Draw.factor();
        int sw = (int) (width * f), sh = (int) (height * f);
        float t = Math.min(1f, (System.currentTimeMillis() - opened) / 260f);
        float ease = 1 - (1 - t) * (1 - t) * (1 - t);
        float s = fit() * (Theme.slide ? 1 : 0.9f + 0.1f * ease);
        float offset = Theme.slide ? (1 - ease) * sh : 0;
        px = (sw - W) / 2;
        py = (sh - H) / 2;
        // pozycja myszy w układzie panelu (po odwróceniu skali animacji)
        mx = (int) ((mouseX * f - sw / 2.0) / s + sw / 2.0);
        my = (int) ((mouseY * f - offset - sh / 2.0) / s + sh / 2.0);
        buttons.clear();

        Draw.begin(g);
        g.pose().translate(sw / 2f, sh / 2f + offset);
        g.pose().scale(s, s);
        g.pose().translate(-sw / 2f, -sh / 2f);

        long now = System.nanoTime();
        frame = 1 - (float) Math.exp(-14 * Math.min(0.1, (now - lastFrame) / 1e9));
        lastFrame = now;

        Theme th = Theme.current;
        Draw.shadow(g, px, py, W, H, 24);
        Draw.round(g, px, py, W, H, 24, th.bg);
        sidebar(g);

        int x = px + SIDE + 18, y = py + 66, w = W - SIDE - 36;
        Draw.big(g, TABS[tab], x, py + 22, th.text);
        pill(g, px + W - 50, py + 18, 30, 30, "×", th.card, th.text, this::onClose);

        if (tab == 0 || tab == 3) {
            Draw.round(g, x, y, w, 34, 12, th.card);
            boolean caret = System.currentTimeMillis() / 500 % 2 == 0;
            Draw.text(g, query.isEmpty() ? (tab == 0 ? "Szukaj gracza" : "Szukaj moda") : query + (caret ? "|" : ""),
                    x + 14, y + 13, w - 28, query.isEmpty() ? th.dim : th.text);
            y += 44;
        }
        switch (tab) {
            case 0 -> players(g, x, y, w, mouseX, mouseY);
            case 1 -> profile(g, x, y, w);
            case 2 -> spotify(g, x, y, w);
            case 3 -> mods(g, x, y, w);
            case 5 -> features(g, x, y, w);
            default -> settings(g, x, y, w);
        }
        Draw.end(g);
    }

    private static final int[] TOP_TABS = {0, 2, 3, 5};

    private int tabY(int i) {
        if (i == 4) return H - 106;
        if (i == 1) return H - 60;
        for (int n = 0; n < TOP_TABS.length; n++) if (TOP_TABS[n] == i) return 76 + n * 44;
        return 76;
    }

    private void sidebar(GuiGraphics g) {
        Theme th = Theme.current;
        Draw.round(g, px + 8, py + 8, SIDE - 8, H - 16, 18, th.card);
        Draw.round(g, px + 22, py + 22, 32, 32, 10, th.accent);
        Draw.center(g, "W", px + 38, py + 34, 0xFFFFFFFF);
        Draw.text(g, "Wyspa Mod", px + 62, py + 26, SIDE - 66, th.text);
        Draw.text(g, "1.5", px + 62, py + 43, SIDE - 66, th.dim);

        if (indicator < 0) indicator = tabY(tab);
        indicator += (tabY(tab) - indicator) * frame;
        Draw.round(g, px + 16, py + Math.round(indicator), SIDE - 24, 38, 12, th.accent);
        g.fill(px + 24, py + H - 114, px + SIDE - 16, py + H - 113, (th.dim & 0xFFFFFF) | 0x44000000);
        for (int i = 0; i < TABS.length; i++) {
            int n = i, ty = py + tabY(i);
            if (tab != i) highlight(g, px + 16, ty, SIDE - 24, 38, 12);
            int color = tab == i ? 0xFFFFFFFF : th.text;
            PlayerInfo me = i == 1 && minecraft.player != null && minecraft.getConnection() != null
                    ? minecraft.getConnection().getPlayerInfo(minecraft.player.getUUID()) : null;
            String label = TABS[i];
            if (me != null) {
                PlayerFaceRenderer.draw(g, me.getSkin(), px + 24, ty + 7, 24);
                label = minecraft.getUser().getName();
            } else {
                icon(g, i, px + 28, ty + 11, color);
            }
            Draw.text(g, label, px + 54, ty + 15, SIDE - 68, color);
            buttons.add(new Button(px + 16, ty, SIDE - 24, 38, () -> { tab = n; scroll = 0; query = ""; }));
        }
    }

    /** Małe ikony 16x16 złożone z zaokrąglonych prostokątów. */
    private void icon(GuiGraphics g, int i, int x, int y, int c) {
        switch (i) {
            case 0 -> { Draw.round(g, x + 2, y, 6, 6, 3, c); Draw.round(g, x, y + 8, 10, 8, 4, c);
                        Draw.round(g, x + 10, y + 2, 5, 5, 2, c); Draw.round(g, x + 11, y + 9, 5, 6, 2, c); }
            case 1 -> { Draw.round(g, x + 4, y, 8, 8, 4, c); Draw.round(g, x + 1, y + 10, 14, 6, 3, c); }
            case 2 -> { Draw.round(g, x + 1, y + 10, 7, 6, 3, c); g.fill(x + 6, y, x + 8, y + 13, c);
                        Draw.round(g, x + 6, y, 9, 4, 2, c); }
            case 3 -> { for (int n = 0; n < 4; n++) Draw.round(g, x + n % 2 * 9, y + n / 2 * 9, 7, 7, 2, c); }
            case 5 -> { g.fill(x + 7, y, x + 9, y + 16, c); g.fill(x, y + 7, x + 16, y + 9, c);
                        Draw.round(g, x + 4, y + 4, 8, 8, 4, c); }
            default -> { for (int n = 0; n < 3; n++) { g.fill(x, y + 2 + n * 6, x + 16, y + 4 + n * 6, c);
                        Draw.round(g, x + 2 + n * 4, y + n * 6, 6, 6, 3, c); } }
        }
    }

    /** Płynne podświetlenie po najechaniu. */
    private void highlight(GuiGraphics g, int x, int y, int w, int h, int r) {
        float v = glow.getOrDefault(x * 4096 + y, 0f);
        v += ((hover(x, y, w, h) ? 1 : 0) - v) * frame;
        glow.put(x * 4096 + y, v);
        if (v > 0.03f) Draw.round(g, x, y, w, h, r, (int) (v * 34) << 24 | 0xFFFFFF);
    }

    private boolean hover(int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void pill(GuiGraphics g, int x, int y, int w, int h, String label, int bg, int color, Runnable action) {
        Draw.round(g, x, y, w, h, h / 2, bg);
        highlight(g, x, y, w, h, h / 2);
        Draw.center(g, label, x + w / 2, y + h / 2 - 4, color);
        buttons.add(new Button(x, y, w, h, action));
    }

    private void stat(GuiGraphics g, int x, int y, int w, String name, int dot, String value) {
        Draw.round(g, x, y, w, 68, 16, Theme.current.card);
        Draw.round(g, x + 14, y + 15, 8, 8, 4, dot);
        Draw.text(g, name, x + 28, y + 15, w - 36, dot);
        Draw.big(g, value, x + 14, y + 36, Theme.current.text);
    }

    private void bar(GuiGraphics g, int x, int y, int w, String name, String value, float part, int color) {
        Theme th = Theme.current;
        Draw.round(g, x, y, w, 46, 14, th.card);
        Draw.text(g, name, x + 14, y + 11, 150, th.dim);
        Draw.text(g, value, x + w - 14 - Draw.width(value), y + 11, w, th.text);
        Draw.round(g, x + 14, y + 28, w - 28, 8, 4, th.bg);
        int fill = Math.round((w - 28) * Math.max(0, Math.min(1, part)));
        if (fill >= 8) Draw.round(g, x + 14, y + 28, fill, 8, 4, color);
    }

    private void scrollbar(GuiGraphics g, int y, int rowHeight, int rows, int total) {
        if (total <= rows) return;
        int h = rows * rowHeight - 6, x = px + W - 12;
        Draw.round(g, x, y, 4, h, 2, Theme.current.card);
        Draw.round(g, x, y + h * scroll / total, 4, Math.max(8, h * rows / total), 2, Theme.current.accent);
    }

    private void empty(GuiGraphics g, int x, int y, int w, String message) {
        Draw.round(g, x, y, w, 60, 16, Theme.current.card);
        Draw.center(g, message, x + w / 2, y + 25, Theme.current.dim);
    }

    private void players(GuiGraphics g, int x, int y, int w, int mouseX, int mouseY) {
        if (minecraft.getConnection() == null || minecraft.level == null) return;
        Theme th = Theme.current;
        String q = query.toLowerCase(Locale.ROOT);
        List<PlayerInfo> list = minecraft.getConnection().getOnlinePlayers().stream()
                .filter(i -> i.getProfile().name().toLowerCase(Locale.ROOT).contains(q))
                .sorted(Comparator.comparing((PlayerInfo i) -> i.getProfile().name(), String.CASE_INSENSITIVE_ORDER))
                .toList();
        if (list.isEmpty()) { empty(g, x, y, w, "Brak wyników"); return; }
        int rows = Math.max(1, (py + H - 12 - y) / 54);
        scroll = Math.max(0, Math.min(scroll, list.size() - rows));
        scrollbar(g, y, 54, rows, list.size());
        ItemStack tooltip = ItemStack.EMPTY;
        for (int i = scroll; i < Math.min(list.size(), scroll + rows); i++) {
            PlayerInfo info = list.get(i);
            int ry = y + (i - scroll) * 54;
            Draw.round(g, x, ry, w, 48, 14, th.card);
            PlayerFaceRenderer.draw(g, info.getSkin(), x + 10, ry + 8, 32);
            Draw.text(g, info.getProfile().name(), x + 52, ry + 11, w - 230, th.text);
            Player p = minecraft.level.getPlayerByUUID(info.getProfile().id());
            if (p == null) {
                Draw.text(g, "poza zasięgiem", x + 52, ry + 28, w - 60, th.dim);
                continue;
            }
            Draw.text(g, String.format(Locale.ROOT, "❤ %.1f", p.getHealth() / 2), x + 52, ry + 28, 80, 0xFFFF453A);
            for (int n = 0; n < SLOTS.length; n++) {
                ItemStack stack = p.getItemBySlot(SLOTS[n]);
                int ix = x + w - 172 + n * 27, iy = ry + 12;
                Draw.round(g, ix, iy, 24, 24, 7, th.bg);
                if (stack.isEmpty()) continue;
                g.renderItem(stack, ix + 4, iy + 4);
                g.renderItemDecorations(font, stack, ix + 4, iy + 4);
                if (hover(ix, iy, 24, 24)) tooltip = stack;
            }
        }
        if (!tooltip.isEmpty()) g.setTooltipForNextFrame(font, tooltip, mouseX, mouseY);
    }

    private void profile(GuiGraphics g, int x, int y, int w) {
        if (minecraft.player == null || minecraft.getConnection() == null) return;
        Theme th = Theme.current;
        Player p = minecraft.player;
        Draw.round(g, x, y, w, 72, 16, th.card);
        PlayerInfo info = minecraft.getConnection().getPlayerInfo(p.getUUID());
        if (info != null) PlayerFaceRenderer.draw(g, info.getSkin(), x + 14, y + 12, 48);
        Draw.text(g, minecraft.getUser().getName(), x + 76, y + 24, w - 90, th.text);
        Draw.text(g, p.blockPosition().toShortString(), x + 76, y + 42, w - 90, th.dim);
        int third = (w - 20) / 3;
        stat(g, x, y + 82, third, "ONLINE", 0xFF0A84FF,
                String.valueOf(minecraft.getConnection().getOnlinePlayers().size()));
        stat(g, x + third + 10, y + 82, third, "PING", 0xFFBF5AF2, (info == null ? 0 : info.getLatency()) + " ms");
        stat(g, x + 2 * third + 20, y + 82, third, "FPS", 0xFF30D158, String.valueOf(minecraft.getFps()));
        bar(g, x, y + 160, w, "Życie", String.format(Locale.ROOT, "%.1f / %.1f serc", p.getHealth() / 2,
                p.getMaxHealth() / 2), p.getHealth() / p.getMaxHealth(), 0xFFFF453A);
        bar(g, x, y + 214, w, "Głód", p.getFoodData().getFoodLevel() + " / 20",
                p.getFoodData().getFoodLevel() / 20f, 0xFFFF9F0A);
        bar(g, x, y + 268, w, "Doświadczenie", "Poziom " + minecraft.player.experienceLevel,
                minecraft.player.experienceProgress, 0xFF30D158);
    }

    private void spotify(GuiGraphics g, int x, int y, int w) {
        Theme th = Theme.current;
        Draw.round(g, x, y, w, 300, 18, th.card);
        double time = System.nanoTime() / 2.0e8;
        for (int i = 0; i < 21; i++) {
            int h = Spotify.playing ? 10 + (int) (Math.abs(Math.sin(time + i * 0.8) * Math.cos(time * 0.6 + i)) * 80) : 8;
            Draw.round(g, x + w / 2 - 167 + i * 16, y + 74 - h / 2, 10, h, 5, 0xFF1DB954);
        }
        boolean has = !Spotify.title.isEmpty();
        String title = has ? Spotify.title : "Włącz muzykę w aplikacji Spotify";
        String artist = has ? Spotify.artist : "Tylko aplikacja na komputerze, nie przeglądarka";
        Draw.center(g, clip(title, w - 40), x + w / 2, y + 148, th.text);
        Draw.center(g, clip(artist, w - 40), x + w / 2, y + 172, th.dim);
        pill(g, x + w / 2 - 170, y + 224, 100, 40, "Wstecz", th.bg, th.text, () -> Spotify.control(0));
        pill(g, x + w / 2 - 60, y + 224, 120, 40, Spotify.playing ? "Pauza" : "Odtwórz", 0xFF1DB954, 0xFFFFFFFF,
                () -> Spotify.control(1));
        pill(g, x + w / 2 + 70, y + 224, 100, 40, "Dalej", th.bg, th.text, () -> Spotify.control(2));
    }

    private String clip(String s, int max) {
        if (Draw.width(s) <= max) return s;
        while (!s.isEmpty() && Draw.width(s + "...") > max) s = s.substring(0, s.length() - 1);
        return s + "...";
    }

    private void mods(GuiGraphics g, int x, int y, int w) {
        Theme th = Theme.current;
        String q = query.toLowerCase(Locale.ROOT);
        List<ModMetadata> list = FabricLoader.getInstance().getAllMods().stream()
                .map(m -> m.getMetadata())
                .filter(m -> m.getName().toLowerCase(Locale.ROOT).contains(q))
                .sorted(Comparator.comparing(ModMetadata::getName, String.CASE_INSENSITIVE_ORDER))
                .toList();
        if (list.isEmpty()) { empty(g, x, y, w, "Brak wyników"); return; }
        int rows = Math.max(1, (py + H - 12 - y) / 40);
        scroll = Math.max(0, Math.min(scroll, list.size() - rows));
        scrollbar(g, y, 40, rows, list.size());
        for (int i = scroll; i < Math.min(list.size(), scroll + rows); i++) {
            ModMetadata m = list.get(i);
            int ry = y + (i - scroll) * 40;
            Draw.round(g, x, ry, w, 34, 12, th.card);
            Draw.text(g, m.getName(), x + 14, ry + 12, w - 170, th.text);
            Draw.text(g, m.getVersion().getFriendlyString(), x + w - 144, ry + 12, 130, th.dim);
        }
    }

    private void toggle(GuiGraphics g, int x, int y, int w, String name, boolean on, Runnable action) {
        Theme th = Theme.current;
        Draw.round(g, x, y, w, 40, 14, th.card);
        highlight(g, x, y, w, 40, 14);
        Draw.text(g, name, x + 14, y + 16, w - 80, th.text);
        Draw.round(g, x + w - 56, y + 8, 42, 24, 12, on ? 0xFF30D158 : 0xFF5A5A60);
        Draw.round(g, x + w - (on ? 36 : 54), y + 10, 20, 20, 10, 0xFFFFFFFF);
        buttons.add(new Button(x, y, w, 40, () -> { action.run(); Hud.save(); Theme.save(); }));
    }

    private void features(GuiGraphics g, int x, int y, int w) {
        toggle(g, x, y, w, "Ramka na uderzonym celu (tylko gdy widoczny)", Hud.box, () -> Hud.box = !Hud.box);
        toggle(g, x, y + 46, w, "Karta celu z życiem", Hud.card, () -> Hud.card = !Hud.card);
        toggle(g, x, y + 92, w, "Efekty uderzenia", Hud.effects, () -> Hud.effects = !Hud.effects);
        pill(g, x, y + 138, w, 32, "Rodzaj efektu: " + Hud.EFFECTS[Hud.effect], Theme.current.card,
                Theme.current.text, () -> { Hud.effect = (Hud.effect + 1) % Hud.EFFECTS.length; Hud.save(); });
        toggle(g, x, y + 178, w, "Armor HUD", Hud.armor, () -> Hud.armor = !Hud.armor);
        toggle(g, x, y + 224, w, "FPS HUD", Hud.fps, () -> Hud.fps = !Hud.fps);
        toggle(g, x, y + 270, w, "Dynamic Island", Theme.island, () -> Theme.island = !Theme.island);
    }

    private void settings(GuiGraphics g, int x, int y, int w) {
        Theme th = Theme.current;
        pill(g, x, y, w, 48, "Edytuj HUD", th.accent, 0xFFFFFFFF,
                () -> minecraft.setScreen(new HudEditScreen(this)));
        int half = (w - 10) / 2, my0 = y + 60;
        pill(g, x, my0, half, 36, "Wszystkie opcje", th.card, th.text,
                () -> minecraft.setScreen(new OptionsScreen(this, minecraft.options)));
        pill(g, x + half + 10, my0, half, 36, "Grafika", th.card, th.text,
                () -> minecraft.setScreen(new VideoSettingsScreen(this, minecraft, minecraft.options)));
        pill(g, x, my0 + 46, half, 36, "Dźwięk", th.card, th.text,
                () -> minecraft.setScreen(new SoundOptionsScreen(this, minecraft.options)));
        pill(g, x + half + 10, my0 + 46, half, 36, "Sterowanie", th.card, th.text,
                () -> minecraft.setScreen(new ControlsScreen(this, minecraft.options)));
        Draw.text(g, "KOLOR AKCENTU", x + 4, y + 156, w, th.dim);
        for (int i = 0; i < Theme.ACCENTS.length; i++) {
            int n = i;
            swatch(g, x + 6 + i * 42, y + 176, Theme.ACCENTS[i], i == Theme.accentIndex,
                    () -> { Theme.colors(n, Theme.backgroundIndex); Theme.save(); });
        }
        Draw.text(g, "KOLOR TŁA", x + 4, y + 214, w, th.dim);
        for (int i = 0; i < Theme.BACKGROUNDS.length; i++) {
            int n = i;
            swatch(g, x + 6 + i * 42, y + 234, Theme.BACKGROUNDS[i][0] | 0xFF000000, i == Theme.backgroundIndex,
                    () -> { Theme.colors(Theme.accentIndex, n); Theme.save(); });
        }
        pill(g, x, y + 272, w, 32, "Animacja otwierania: " + (Theme.slide ? "wysuwanie" : "powiększanie"),
                th.card, th.text, () -> { Theme.slide = !Theme.slide; Theme.save(); });
        toggle(g, x, y + 310, w, "Liquid glass (styl iOS)", Hud.glass, () -> Hud.glass = !Hud.glass);
    }

    private void swatch(GuiGraphics g, int x, int y, int color, boolean selected, Runnable action) {
        Theme th = Theme.current;
        if (selected) Draw.round(g, x - 4, y - 4, 36, 36, 18, th.text);
        else Draw.round(g, x - 1, y - 1, 30, 30, 15, th.dim);
        Draw.round(g, x, y, 28, 28, 14, color);
        highlight(g, x, y, 28, 28, 14);
        buttons.add(new Button(x, y, 28, 28, action));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            for (Button b : List.copyOf(buttons)) {
                if (hover(b.x, b.y, b.w, b.h)) {
                    b.action.run();
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double dx, double dy) {
        scroll = Math.max(0, scroll - (int) Math.signum(dy));
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if ((tab == 0 || tab == 3) && query.length() < 32 && event.codepoint() >= 32) {
            query += new String(Character.toChars(event.codepoint()));
            scroll = 0;
            return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (Wyspa.openKey.matches(event)) {
            onClose();
            return true;
        }
        if (event.key() == GLFW.GLFW_KEY_BACKSPACE && !query.isEmpty()) {
            query = query.substring(0, query.length() - 1);
            scroll = 0;
            return true;
        }
        return super.keyPressed(event);
    }
}
